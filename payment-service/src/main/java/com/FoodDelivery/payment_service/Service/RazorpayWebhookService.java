package com.FoodDelivery.payment_service.Service;

import java.nio.charset.StandardCharsets;

import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.FoodDelivery.payment_service.Exception.PaymentVerificationException;
import com.FoodDelivery.payment_service.Model.Payment;
import com.FoodDelivery.payment_service.Model.PaymentStatus;
import com.FoodDelivery.payment_service.Processor.RazorpayGateway;
import com.FoodDelivery.payment_service.Repo.PaymentRepo;

@Service
public class RazorpayWebhookService { // not @Transactional: Razorpay and Kafka calls must not hold a DB connection

	private static final Logger log = LoggerFactory.getLogger(RazorpayWebhookService.class);
	private static final int MAX_BODY_BYTES = 1_000_000;

	private enum Outcome {
		CAPTURED, DUPLICATE, IGNORE
	}

	private record Decision(Outcome outcome, Payment payment) {
	}

	private record Captured(String razorpayPaymentId, String razorpayOrderId, long amountPaise) {
	}

	private final PaymentRepo paymentRepo;
	private final RazorpayGateway razorpay;
	private final PaymentEventPublisher publisher;
	private final TransactionTemplate tx;

	public RazorpayWebhookService(PaymentRepo paymentRepo, RazorpayGateway razorpay, PaymentEventPublisher publisher,
			PlatformTransactionManager txManager) {
		this.paymentRepo = paymentRepo;
		this.razorpay = razorpay;
		this.publisher = publisher;
		this.tx = new TransactionTemplate(txManager);
	}

	public void handle(byte[] body, String signature) {
		if (body.length > MAX_BODY_BYTES) {
			throw new PaymentVerificationException("Webhook body too large");
		}
		if (signature == null || !razorpay.verifyWebhookSignature(body, signature)) {
			throw new PaymentVerificationException("Invalid webhook signature");
		}

		Captured captured = parseCaptured(body);
		if (captured == null) {
			return; // 200: not an event we act on, so Razorpay must not retry it
		}

		Payment payment = paymentRepo.findByRazorpayOrderId(captured.razorpayOrderId()).orElse(null);
		if (payment == null) {
			log.warn("No payment for Razorpay order {} (payment {}), ignoring", captured.razorpayOrderId(),
					captured.razorpayPaymentId());
			return;
		}
		if (RazorpayGateway.toPaise(payment.getAmount()) != captured.amountPaise()) {
			log.error("Amount mismatch for Razorpay order {}: expected {} paise, got {}. Ignoring.",
					captured.razorpayOrderId(), RazorpayGateway.toPaise(payment.getAmount()), captured.amountPaise());
			return;
		}

		Decision d = tx.execute(status -> decide(payment.getId(), captured.razorpayPaymentId()));
		switch (d.outcome()) {
		case CAPTURED -> publisher.publishCaptured(d.payment()); // throws if Kafka is down, so Razorpay retries
		case DUPLICATE -> refundDuplicate(d.payment(), captured.razorpayPaymentId());
		case IGNORE -> log.info("Webhook for payment {} (status {}) needs no action", d.payment().getId(),
				d.payment().getStatus());
		}
	}

	/** Returns null when the body is not a usable payment.captured event. */
	private Captured parseCaptured(byte[] body) {
		try {
			JSONObject event = new JSONObject(new String(body, StandardCharsets.UTF_8));
			String type = event.optString("event", "");
			if (!"payment.captured".equals(type)) {
				log.info("Ignoring Razorpay event {}", type);
				return null;
			}

			JSONObject entity = event.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
			String razorpayPaymentId = entity.getString("id");
			String razorpayOrderId = entity.optString("order_id", null);
			long amountPaise = entity.getLong("amount");
			String currency = entity.optString("currency", RazorpayGateway.CURRENCY);

			if (razorpayOrderId == null) {
				log.warn("Captured payment {} has no order_id, ignoring", razorpayPaymentId);
				return null;
			}
			if (!RazorpayGateway.CURRENCY.equals(currency)) {
				log.error("Captured payment {} is in {}, expected {}. Ignoring.", razorpayPaymentId, currency,
						RazorpayGateway.CURRENCY);
				return null;
			}
			return new Captured(razorpayPaymentId, razorpayOrderId, amountPaise);
		} catch (JSONException e) {
			// the signature was valid, so retrying the same bytes would fail the same way
			log.error("Unreadable Razorpay webhook payload: {}", e.getMessage());
			return null;
		}
	}

	// runs inside the transaction
	private Decision decide(Long paymentId, String razorpayPaymentId) {
		Payment p = paymentRepo.findById(paymentId).orElseThrow();

		if (p.getStatus() == PaymentStatus.PENDING) {
			if (paymentRepo.existsByOrderIdAndStatusAndIdNot(p.getOrderId(), PaymentStatus.SUCCESS, p.getId())) {
				return new Decision(Outcome.DUPLICATE, p); // the order was already paid another way
			}
			p.setStatus(PaymentStatus.SUCCESS);
			p.setTransactionRef(razorpayPaymentId);
			return new Decision(Outcome.CAPTURED, paymentRepo.save(p));
		}
		if (p.getStatus() == PaymentStatus.SUCCESS && razorpayPaymentId.equals(p.getTransactionRef())) {
			// already recorded (e.g. by the browser callback): announce again so a lost
			// event is recovered
			return new Decision(Outcome.CAPTURED, p);
		}
		return new Decision(Outcome.IGNORE, p); // REFUNDED, FAILED, or a different payment
	}

	private void refundDuplicate(Payment p, String razorpayPaymentId) {
		razorpay.refund(razorpayPaymentId, p.getAmount());
		p.setTransactionRef(razorpayPaymentId);
		p.setStatus(PaymentStatus.REFUNDED);
		paymentRepo.save(p);
		log.warn("Order {} was already paid, refunded duplicate payment {}", p.getOrderId(), razorpayPaymentId);
	}
}