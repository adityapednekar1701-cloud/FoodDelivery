package com.FoodDelivery.payment_service.Service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.FoodDelivery.payment_service.Dto.PaymentEvent;
import com.FoodDelivery.payment_service.Exception.PaymentGatewayException;
import com.FoodDelivery.payment_service.Model.Payment;

import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentEventPublisher {

	private static final String TOPIC = "payment-events";

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final JsonMapper jsonMapper;

	public PaymentEventPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
		this.kafkaTemplate = kafkaTemplate;
		this.jsonMapper = jsonMapper;
	}

	public void publishCaptured(Payment p) {
		PaymentEvent event = new PaymentEvent(UUID.randomUUID().toString(), PaymentEvent.PAYMENT_CAPTURED,
				p.getId(), p.getOrderId(), p.getUserId(), p.getTransactionRef(), p.getAmount(), Instant.now());
		String payload = jsonMapper.writeValueAsString(event);
		try {
			kafkaTemplate.send(TOPIC, String.valueOf(p.getOrderId()), payload).get(5, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new PaymentGatewayException("Interrupted while publishing payment event", e);
		} catch (ExecutionException | TimeoutException e) {
			throw new PaymentGatewayException("Could not publish payment event for order " + p.getOrderId(), e);
		}
	}
}