package com.FoodDelivery.order_service.Service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.FoodDelivery.order_service.Dto.OrderEvent;
import com.FoodDelivery.order_service.Model.Order;

import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderEventPublisher {

	private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
	private static final String TOPIC = "order-events";

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final JsonMapper jsonMapper;

	public OrderEventPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
		this.kafkaTemplate = kafkaTemplate;
		this.jsonMapper = jsonMapper;
	}

	public void publish(String eventType, Order order) {
		OrderEvent event = new OrderEvent(UUID.randomUUID().toString(), eventType, order.getId(), order.getUserId(),
				order.getRestaurantId(), order.getTotalAmount(), Instant.now());
		String key = String.valueOf(order.getId());
		String payload = jsonMapper.writeValueAsString(event);

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					send(key, payload, event);
				}
			});
		} else {
			send(key, payload, event);
		}
	}

	private void send(String key, String payload, OrderEvent event) {
		try {
			kafkaTemplate.send(TOPIC, key, payload).whenComplete((result, ex) -> {
				if (ex != null) {
					log.error("FAILED to publish {} [eventId={}] for order #{}", event.eventType(), event.eventId(),
							event.orderId(), ex);
				} else {
					log.info("Published {} [eventId={}] for order #{}", event.eventType(), event.eventId(),
							event.orderId());
				}
			});
		} catch (Exception e) {
			log.error("FAILED to publish {} for order #{}", event.eventType(), event.orderId(), e);
		}
	}
}