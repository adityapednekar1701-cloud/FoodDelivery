package com.FoodDelivery.order_service.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.FoodDelivery.order_service.Client.PaymentGateway;
import com.FoodDelivery.order_service.Client.RestaurantClient;
import com.FoodDelivery.order_service.Dto.ItemValidationResponse;
import com.FoodDelivery.order_service.Dto.OrderEventType;
import com.FoodDelivery.order_service.Dto.OrderItemRequest;
import com.FoodDelivery.order_service.Dto.OrderItemResponse;
import com.FoodDelivery.order_service.Dto.OrderResponse;
import com.FoodDelivery.order_service.Dto.PayOrderResponse;
import com.FoodDelivery.order_service.Dto.PaymentEvent;
import com.FoodDelivery.order_service.Dto.PaymentMethod;
import com.FoodDelivery.order_service.Dto.PaymentRequest;
import com.FoodDelivery.order_service.Dto.PaymentResponse;
import com.FoodDelivery.order_service.Dto.PlaceOrderRequest;
import com.FoodDelivery.order_service.Dto.RazorpayConfirmRequest;
import com.FoodDelivery.order_service.Dto.RazorpayOrderRequest;
import com.FoodDelivery.order_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.order_service.Dto.RazorpayVerifyRequest;
import com.FoodDelivery.order_service.Dto.ValidateItemsRequest;
import com.FoodDelivery.order_service.Exception.InvalidStatusTransitionException;
import com.FoodDelivery.order_service.Exception.OrderConflictException;
import com.FoodDelivery.order_service.Exception.ResourceNotFoundException;
import com.FoodDelivery.order_service.Model.Order;
import com.FoodDelivery.order_service.Model.OrderItem;
import com.FoodDelivery.order_service.Model.OrderStatus;
import com.FoodDelivery.order_service.Repo.OrderRepo;

import feign.FeignException;

@Service
public class OrderService { // no class-level @Transactional on purpose (remote calls must not hold a DB
							// connection)

	private static final Logger log = LoggerFactory.getLogger(OrderService.class);

	private final OrderRepo orderRepo;
	private final RestaurantClient client;
	private final PaymentGateway paymentGateway;
	private final OrderEventPublisher eventPublisher;
	private final TransactionTemplate tx;
	private final boolean mockPaymentsEnabled;

	public OrderService(OrderRepo orderRepo, RestaurantClient client, PaymentGateway paymentGateway,
			OrderEventPublisher eventPublisher, PlatformTransactionManager txManager,
			@Value("${payments.mock-enabled:false}") boolean mockPaymentsEnabled) {
		this.orderRepo = orderRepo;
		this.client = client;
		this.paymentGateway = paymentGateway;
		this.eventPublisher = eventPublisher;
		this.tx = new TransactionTemplate(txManager);
		this.mockPaymentsEnabled = mockPaymentsEnabled;
	}

	// ---------- Commands ----------

	// Called by the Kafka consumer when Razorpay's webhook says a payment was
	// captured
	public void handlePaymentCaptured(PaymentEvent event) {
		if (event.orderId() == null || event.userId() == null || event.paymentId() == null) {
			throw new IllegalArgumentException("Payment event is missing required fields"); // not retryable: goes
																							// straight to the DLT
		}

		// Decide under a row lock, so the browser callback and this consumer can't both
		// mark the order PAID
		Boolean refundNeeded = tx.execute(status -> {
			Order order = orderRepo.findForUpdate(event.orderId()).orElse(null);
			if (order == null) {
				log.warn("Payment {} captured for unknown order {}", event.paymentId(), event.orderId());
				return false;
			}
			if (!order.getUserId().equals(event.userId())) {
				log.error("Payment {} user {} does not match order {} user {}", event.paymentId(), event.userId(),
						order.getId(), order.getUserId());
				return false;
			}
			if (event.paymentId().equals(order.getPaymentId())) {
				return false; // this payment already paid the order (the browser callback got there first)
			}
			if (order.getStatus() == OrderStatus.PLACED) {
				order.setStatus(OrderStatus.PAID);
				order.setPaymentId(event.paymentId());
				eventPublisher.publish(OrderEventType.ORDER_PAID, order);
				return false;
			}
			return true; // cancelled, or already paid by a different payment: the money has to go back
		});

		if (Boolean.TRUE.equals(refundNeeded)) {
			try {
				paymentGateway.refund(event.userId(), event.paymentId());
				log.warn("Refunded payment {} because order {} could not accept it", event.paymentId(),
						event.orderId());
			} catch (FeignException.Conflict e) {
				// already refunded by an earlier delivery of this event: carry on
			}
		}
	}

	public OrderResponse placeOrder(Long userId, String idempotencyKey, PlaceOrderRequest req) {
		// 1. Idempotency first: a replay makes no remote call and publishes nothing
		Optional<OrderResponse> replay = findReplay(userId, idempotencyKey, req);
		if (replay.isPresent()) {
			return replay.get();
		}

		// 2. Validate with restaurant-service (no DB transaction open)
		List<Long> menuItemIds = req.items().stream().map(OrderItemRequest::menuItemId).distinct().toList();
		List<ItemValidationResponse> validatedItems = client
				.validateItems(new ValidateItemsRequest(req.restaurantId(), menuItemIds));
		Map<Long, ItemValidationResponse> itemMap = validatedItems.stream()
				.collect(Collectors.toMap(ItemValidationResponse::itemId, Function.identity(), (a, b) -> a));

		// 3. Check availability and build the order from trusted data
		Order order = new Order();
		order.setUserId(userId);
		order.setRestaurantId(req.restaurantId());
		order.setStatus(OrderStatus.PLACED);
		order.setDeliveryAddress(req.deliveryAddress());
		order.setIdempotencyKey(idempotencyKey);

		BigDecimal total = BigDecimal.ZERO;
		for (OrderItemRequest itemReq : req.items()) {
			ItemValidationResponse validated = itemMap.get(itemReq.menuItemId());
			if (validated == null) {
				throw new OrderConflictException("Menu item not found: " + itemReq.menuItemId());
			}
			if (!validated.available()) {
				throw new OrderConflictException("Menu item is currently unavailable: " + validated.name());
			}
			OrderItem item = new OrderItem();
			item.setMenuItemId(validated.itemId());
			item.setItemName(validated.name());
			item.setUnitPrice(validated.price());
			item.setQuantity(itemReq.quantity());
			order.addItem(item);
			total = total.add(validated.price().multiply(BigDecimal.valueOf(itemReq.quantity())));
		}
		order.setTotalAmount(total);

		// 4. Short transaction: save, event goes out only after commit
		try {
			return tx.execute(status -> {
				Order saved = orderRepo.saveAndFlush(order);
				eventPublisher.publish(OrderEventType.ORDER_PLACED, saved);
				return toResponse(saved);
			});
		} catch (DataIntegrityViolationException e) {
			// a concurrent request with the same key won the race: return its order
			return findReplay(userId, idempotencyKey, req).orElseThrow(() -> e);
		}
	}

	// Mock-processor payment flow
	public PayOrderResponse payOrder(Long userId, Long orderId, PaymentMethod method, String idempotencyKey) {
		if (!mockPaymentsEnabled) {
			throw new OrderConflictException("Mock payments are disabled. Pay with Razorpay.");
		}
		Order order = findUserOrder(orderId, userId);
		if (order.getStatus() != OrderStatus.PLACED) {
			throw new InvalidStatusTransitionException("Cannot pay for order in status: " + order.getStatus());
		}

		// remote call, no DB transaction open
		PaymentResponse paymentRes = paymentGateway.charge(userId, idempotencyKey,
				new PaymentRequest(order.getId(), order.getTotalAmount(), method));

		return tx.execute(status -> {
			Order fresh = findOrderForUpdate(orderId);
			if ("SUCCESS".equalsIgnoreCase(paymentRes.status()) && fresh.getStatus() == OrderStatus.PLACED) {
				fresh.setStatus(OrderStatus.PAID);
				fresh.setPaymentId(paymentRes.id());
				eventPublisher.publish(OrderEventType.ORDER_PAID, fresh);
			}
			return new PayOrderResponse(toResponse(fresh), paymentRes.status(), paymentRes.failureReason());
		});
	}

	// Razorpay step 1: create the Razorpay order; the browser then opens Checkout
	// with the result
	public RazorpayOrderResponse initiateRazorpayPayment(Long userId, Long orderId, String idempotencyKey) {
		Order order = findUserOrder(orderId, userId);
		if (order.getStatus() != OrderStatus.PLACED) {
			throw new InvalidStatusTransitionException("Cannot pay for order in status: " + order.getStatus());
		}

		// remote call, no DB transaction open
		return paymentGateway.createRazorpayOrder(userId, idempotencyKey,
				new RazorpayOrderRequest(order.getId(), order.getTotalAmount()));
	}

	// Razorpay step 2: payment-service verifies the signature, then the order
	// becomes PAID
	public PayOrderResponse confirmRazorpayPayment(Long userId, Long orderId, RazorpayConfirmRequest req) {
		Order order = findUserOrder(orderId, userId);

		if (order.getStatus() == OrderStatus.CANCELLED) {
			// Checkout finished after the cancel: the money was taken, so verify it and
			// give it back
			PaymentResponse late = paymentGateway.verifyRazorpay(userId, new RazorpayVerifyRequest(orderId,
					req.razorpayOrderId(), req.razorpayPaymentId(), req.razorpaySignature()));
			paymentGateway.refund(userId, late.id());
			throw new InvalidStatusTransitionException("The order was cancelled, so your payment has been refunded");
		}

		if (order.getStatus() != OrderStatus.PLACED && order.getStatus() != OrderStatus.PAID) {
			throw new InvalidStatusTransitionException("Cannot pay for order in status: " + order.getStatus());
		}

		// remote call, no DB transaction open
		PaymentResponse payment = paymentGateway.verifyRazorpay(userId, new RazorpayVerifyRequest(orderId,
				req.razorpayOrderId(), req.razorpayPaymentId(), req.razorpaySignature()));
		if (!"SUCCESS".equalsIgnoreCase(payment.status())) {
			throw new OrderConflictException("Payment was not successful");
		}

		return tx.execute(status -> {
			Order fresh = findOrderForUpdate(orderId);
			if (fresh.getStatus() == OrderStatus.PLACED) {
				fresh.setStatus(OrderStatus.PAID);
				fresh.setPaymentId(payment.id());
				eventPublisher.publish(OrderEventType.ORDER_PAID, fresh);
			} else if (!(fresh.getStatus() == OrderStatus.PAID && payment.id().equals(fresh.getPaymentId()))) {
				// e.g. the order was cancelled while Checkout was open
				throw new InvalidStatusTransitionException("Cannot pay for order in status: " + fresh.getStatus());
			}
			return new PayOrderResponse(toResponse(fresh), payment.status(), null);
		});
	}

	@Transactional
	public OrderResponse updateOrderStatus(Long id, OrderStatus nextStatus) {
		if (nextStatus == OrderStatus.PAID || nextStatus == OrderStatus.CANCELLED) {
			throw new InvalidStatusTransitionException("PAID and CANCELLED are set only by the pay and cancel flows");
		}
		Order order = findOrderForUpdate(id);
		if (!order.getStatus().canMoveTo(nextStatus)) {
			throw new InvalidStatusTransitionException(
					"Cannot transition order from " + order.getStatus() + " to " + nextStatus);
		}
		order.setStatus(nextStatus);
		return toResponse(order);
	}

	public OrderResponse cancelOrder(Long userId, Long id) {
		Order order = findUserOrder(id, userId);
		OrderStatus before = order.getStatus();
		if (!before.canMoveTo(OrderStatus.CANCELLED)) {
			throw new InvalidStatusTransitionException("Cannot cancel order in status " + before);
		}

		// remote refund call outside any DB transaction
		if (before == OrderStatus.PAID) {
			if (order.getPaymentId() == null) {
				throw new OrderConflictException("Cannot cancel: payment reference is missing for this paid order");
			}
			try {
				paymentGateway.refund(order.getUserId(), order.getPaymentId());
			} catch (FeignException.Conflict e) {
				// already refunded by an earlier attempt that did not finish cancelling: carry
				// on
			}
		}

		return tx.execute(status -> {
			Order fresh = findUserOrderForUpdate(id, userId);
			if (fresh.getStatus() != before) {
				// e.g. a payment landed (or an admin moved the order) after we checked: don't
				// cancel on stale information
				throw new OrderConflictException("The order changed while cancelling, please try again");
			}
			fresh.setStatus(OrderStatus.CANCELLED);
			eventPublisher.publish(OrderEventType.ORDER_CANCELLED, fresh);
			return toResponse(fresh);
		});
	}

	// ---------- Queries ----------

	@Transactional(readOnly = true)
	public OrderResponse getOrder(Long userId, Long id) {
		return toResponse(findUserOrder(id, userId));
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> getUserOrders(Long userId, OrderStatus status) {
		List<Order> orders = (status == null) ? orderRepo.findByUserIdOrderByCreatedAtDesc(userId)
				: orderRepo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);
		return orders.stream().map(this::toResponse).toList();
	}

	// ---------- Helpers ----------

	private Optional<OrderResponse> findReplay(Long userId, String idempotencyKey, PlaceOrderRequest req) {
		return tx.execute(status -> orderRepo.findByUserIdAndIdempotencyKey(userId, idempotencyKey).map(o -> {
			assertSameRequest(o, req);
			return toResponse(o);
		}));
	}

	private void assertSameRequest(Order o, PlaceOrderRequest req) {
		Map<Long, Integer> stored = o.getItems().stream()
				.collect(Collectors.toMap(OrderItem::getMenuItemId, OrderItem::getQuantity, Integer::sum));
		Map<Long, Integer> requested = req.items().stream()
				.collect(Collectors.toMap(OrderItemRequest::menuItemId, OrderItemRequest::quantity, Integer::sum));
		if (!o.getRestaurantId().equals(req.restaurantId()) || !stored.equals(requested)) {
			throw new OrderConflictException("Idempotency-Key was already used with a different request");
		}
	}

	private Order findUserOrder(Long id, Long userId) {
		return orderRepo.findByIdAndUserId(id, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
	}

	// must be called inside a transaction (it takes a row lock)
	private Order findOrderForUpdate(Long id) {
		return orderRepo.findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
	}

	// must be called inside a transaction (it takes a row lock)
	private Order findUserOrderForUpdate(Long id, Long userId) {
		Order o = findOrderForUpdate(id);
		if (!o.getUserId().equals(userId)) {
			throw new ResourceNotFoundException("Order not found: " + id);
		}
		return o;
	}

	private OrderResponse toResponse(Order o) {
		List<OrderItemResponse> items = o.getItems().stream().map(this::toItemResponse).toList();
		return new OrderResponse(o.getId(), o.getUserId(), o.getRestaurantId(), o.getStatus(), o.getTotalAmount(),
				o.getDeliveryAddress(), o.getCreatedAt(), items);
	}

	private OrderItemResponse toItemResponse(OrderItem i) {
		BigDecimal lineTotal = i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
		return new OrderItemResponse(i.getMenuItemId(), i.getItemName(), i.getUnitPrice(), i.getQuantity(), lineTotal);
	}
}