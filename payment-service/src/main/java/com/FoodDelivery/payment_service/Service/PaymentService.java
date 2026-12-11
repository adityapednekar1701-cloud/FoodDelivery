package com.FoodDelivery.payment_service.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.FoodDelivery.payment_service.Dto.PaymentRequest;
import com.FoodDelivery.payment_service.Dto.PaymentResponse;
import com.FoodDelivery.payment_service.Dto.RazorpayOrderRequest;
import com.FoodDelivery.payment_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.payment_service.Dto.RazorpayVerifyRequest;
import com.FoodDelivery.payment_service.Model.Payment;
import com.FoodDelivery.payment_service.Model.PaymentMethod;
import com.FoodDelivery.payment_service.Model.PaymentStatus;
import com.FoodDelivery.payment_service.Processor.PaymentProcessor;
import com.FoodDelivery.payment_service.Processor.PaymentResult;
import com.FoodDelivery.payment_service.Processor.RazorpayGateway;
import com.FoodDelivery.payment_service.Repo.PaymentRepo;
import com.FoodDelivery.payment_service.Exception.PaymentConflictException;
import com.FoodDelivery.payment_service.Exception.PaymentVerificationException;
import com.FoodDelivery.payment_service.Exception.ResourceNotFoundException;

@Service
public class PaymentService {

	private final PaymentRepo paymentRepo;
	private final PaymentProcessor paymentProcessor;
	private final RazorpayGateway razorpay;

	public PaymentService(PaymentRepo paymentRepo, PaymentProcessor paymentProcessor, RazorpayGateway razorpay) {
		this.paymentRepo = paymentRepo;
		this.paymentProcessor = paymentProcessor;
		this.razorpay = razorpay;
	}

	// ---------- Commands: mock processor flow ----------

	public PaymentResponse makePayment(Long userId, String idempotencyKey, PaymentRequest req) {
		if (req.method() == PaymentMethod.RAZORPAY) {
			throw new PaymentConflictException("Use the Razorpay flow for method RAZORPAY");
		}

		// 1. Idempotency check
		Optional<Payment> existing = paymentRepo.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
		if (existing.isPresent()) {
			Payment p = existing.get();
			if (!p.getOrderId().equals(req.orderId()) || p.getAmount().compareTo(req.amount()) != 0) {
				throw new PaymentConflictException("Idempotency-Key was already used with a different request");
			}
			return toResponse(p);
		}

		// 2. Prevent paying twice for the same order
		if (paymentRepo.existsByOrderIdAndStatus(req.orderId(), PaymentStatus.SUCCESS)) {
			throw new PaymentConflictException("Order is already paid: " + req.orderId());
		}

		// 3. Save initial PENDING row
		Payment payment = new Payment();
		payment.setOrderId(req.orderId());
		payment.setUserId(userId);
		payment.setAmount(req.amount());
		payment.setCurrency("INR");
		payment.setMethod(req.method());
		payment.setStatus(PaymentStatus.PENDING);
		payment.setIdempotencyKey(idempotencyKey);
		payment = paymentRepo.save(payment);

		// 4. Call processor (outside any DB transaction)
		PaymentResult result;
		try {
			result = paymentProcessor.process(req.amount(), req.method());
		} catch (RuntimeException e) {
			// technical failure: don't leave the row PENDING, then let the caller see a 5xx
			payment.setStatus(PaymentStatus.FAILED);
			payment.setFailureReason("Processor error: " + e.getClass().getSimpleName());
			paymentRepo.save(payment);
			throw e;
		}

		// 5. Final status
		if (result.success()) {
			payment.setStatus(PaymentStatus.SUCCESS);
			payment.setTransactionRef(UUID.randomUUID().toString());
		} else {
			payment.setStatus(PaymentStatus.FAILED);
			payment.setFailureReason(result.failureReason());
		}
		return toResponse(paymentRepo.save(payment));
	}

	// ---------- Commands: Razorpay flow ----------

	/**
	 * Step 1: create a Razorpay order and a PENDING payment row. Idempotent per
	 * (user, key).
	 */
	public RazorpayOrderResponse createRazorpayOrder(Long userId, String idempotencyKey, RazorpayOrderRequest req) {
		Optional<Payment> existing = paymentRepo.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
		if (existing.isPresent()) {
			Payment p = existing.get();
			if (!p.getOrderId().equals(req.orderId()) || p.getAmount().compareTo(req.amount()) != 0
					|| p.getRazorpayOrderId() == null) {
				throw new PaymentConflictException("Idempotency-Key was already used with a different request");
			}
			return toRazorpayResponse(p);
		}

		if (paymentRepo.existsByOrderIdAndStatus(req.orderId(), PaymentStatus.SUCCESS)) {
			throw new PaymentConflictException("Order is already paid: " + req.orderId());
		}

		// reuse the open Razorpay order instead of creating a second payable one
		Optional<Payment> open = paymentRepo.findFirstByOrderIdAndUserIdAndMethodAndStatusOrderByIdDesc(req.orderId(),
				userId, PaymentMethod.RAZORPAY, PaymentStatus.PENDING);
		if (open.isPresent() && open.get().getRazorpayOrderId() != null
				&& open.get().getAmount().compareTo(req.amount()) == 0) {
			return toRazorpayResponse(open.get());
		}

		// remote call to Razorpay, no DB transaction open
		String razorpayOrderId = razorpay.createOrder(req.amount(), "order_" + req.orderId());

		Payment payment = new Payment();
		payment.setOrderId(req.orderId());
		payment.setUserId(userId);
		payment.setAmount(req.amount());
		payment.setCurrency(RazorpayGateway.CURRENCY);
		payment.setMethod(PaymentMethod.RAZORPAY);
		payment.setStatus(PaymentStatus.PENDING);
		payment.setIdempotencyKey(idempotencyKey);
		payment.setRazorpayOrderId(razorpayOrderId);
		return toRazorpayResponse(paymentRepo.save(payment));
	}

	/**
	 * Step 2: verify the signature Razorpay Checkout returned, then mark the
	 * payment SUCCESS. No @Transactional on purpose: it may call Razorpay (refund)
	 * and the REFUNDED row must survive the exception thrown afterwards.
	 */
	public PaymentResponse verifyRazorpayPayment(Long userId, RazorpayVerifyRequest req) {
		Payment p = paymentRepo.findByRazorpayOrderIdAndUserId(req.razorpayOrderId(), userId)
				.orElseThrow(() -> new ResourceNotFoundException("Payment not found for this Razorpay order"));

		if (!p.getOrderId().equals(req.orderId())) {
			throw new PaymentConflictException("Payment does not belong to order " + req.orderId());
		}
		if (p.getStatus() == PaymentStatus.SUCCESS) { // replay of a confirm that already worked (or the webhook got
														// there first)
			if (req.razorpayPaymentId().equals(p.getTransactionRef())) {
				return toResponse(p);
			}
			throw new PaymentConflictException("Order is already paid: " + req.orderId());
		}
		if (p.getStatus() != PaymentStatus.PENDING) {
			throw new PaymentConflictException("Cannot verify payment in status: " + p.getStatus());
		}

		if (!razorpay.verifySignature(p.getRazorpayOrderId(), req.razorpayPaymentId(), req.razorpaySignature())) {
			throw new PaymentVerificationException("Invalid payment signature");
		}

		// another payment already paid this order: give this money back
		if (paymentRepo.existsByOrderIdAndStatusAndIdNot(p.getOrderId(), PaymentStatus.SUCCESS, p.getId())) {
			razorpay.refund(req.razorpayPaymentId(), p.getAmount());
			p.setStatus(PaymentStatus.REFUNDED);
			p.setTransactionRef(req.razorpayPaymentId());
			paymentRepo.save(p);
			throw new PaymentConflictException("Order is already paid; this payment was refunded");
		}

		p.setStatus(PaymentStatus.SUCCESS);
		p.setTransactionRef(req.razorpayPaymentId()); // pay_xxx, needed later for refunds
		return toResponse(paymentRepo.save(p));
	}

	// No @Transactional on purpose: the Razorpay refund is a remote call and must
	// not hold a DB connection
	public PaymentResponse refundPayment(Long userId, Long id) {
		Payment payment = findUserPayment(id, userId);

		if (!payment.getStatus().canMoveTo(PaymentStatus.REFUNDED)) {
			throw new PaymentConflictException("Cannot refund payment in status: " + payment.getStatus());
		}

		if (payment.getMethod() == PaymentMethod.RAZORPAY) {
			razorpay.refund(payment.getTransactionRef(), payment.getAmount());
		}

		payment.setStatus(PaymentStatus.REFUNDED);
		return toResponse(paymentRepo.save(payment));
	}

	// ---------- Queries ----------

	@Transactional(readOnly = true)
	public PaymentResponse getPayment(Long userId, Long id) {
		return toResponse(findUserPayment(id, userId));
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> getPaymentsByOrder(Long userId, Long orderId) {
		return paymentRepo.findByOrderIdAndUserIdOrderByCreatedAtDesc(orderId, userId).stream().map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> getUserPayments(Long userId, PaymentStatus status) {
		List<Payment> payments = (status == null) ? paymentRepo.findByUserIdOrderByCreatedAtDesc(userId)
				: paymentRepo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);

		return payments.stream().map(this::toResponse).toList();
	}

	// ---------- Helpers ----------

	private Payment findUserPayment(Long id, Long userId) {
		return paymentRepo.findByIdAndUserId(id, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + id));
	}

	private RazorpayOrderResponse toRazorpayResponse(Payment p) {
		return new RazorpayOrderResponse(p.getId(), p.getRazorpayOrderId(), razorpay.keyId(),
				RazorpayGateway.toPaise(p.getAmount()), p.getCurrency());
	}

	private PaymentResponse toResponse(Payment p) {
		return new PaymentResponse(p.getId(), p.getOrderId(), p.getUserId(), p.getAmount(), p.getCurrency(),
				p.getMethod(), p.getStatus(), p.getTransactionRef(), p.getFailureReason(), p.getCreatedAt());
	}
}