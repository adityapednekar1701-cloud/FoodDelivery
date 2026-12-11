package com.FoodDelivery.order_service.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.FoodDelivery.order_service.Dto.PaymentEvent;
import com.FoodDelivery.order_service.Service.OrderService;

import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentEventConsumer {

	private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

	private final JsonMapper jsonMapper;
	private final OrderService orderService;

	public PaymentEventConsumer(JsonMapper jsonMapper, OrderService orderService) {
		this.jsonMapper = jsonMapper;
		this.orderService = orderService;
	}

	@KafkaListener(topics = "payment-events")
	public void onPaymentEvent(@Payload String payload) {
		PaymentEvent event = jsonMapper.readValue(payload, PaymentEvent.class); // bad JSON goes straight to the DLT
		if (!PaymentEvent.PAYMENT_CAPTURED.equals(event.eventType())) {
			log.info("Ignoring payment event type {}", event.eventType());
			return;
		}
		orderService.handlePaymentCaptured(event);
	}
}