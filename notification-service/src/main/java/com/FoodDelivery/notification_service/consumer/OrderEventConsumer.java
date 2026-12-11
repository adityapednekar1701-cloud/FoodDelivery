package com.FoodDelivery.notification_service.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.FoodDelivery.notification_service.Dto.OrderEvent;
import com.FoodDelivery.notification_service.Service.NotificationService;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderEventConsumer {

	private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

	private final JsonMapper jsonMapper;
	private final NotificationService notificationService;

	public OrderEventConsumer(JsonMapper jsonMapper, NotificationService notificationService) {
		this.jsonMapper = jsonMapper;
		this.notificationService = notificationService;
	}

	@KafkaListener(topics = "order-events")
	public void onOrderEvent(@Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key,
			@Payload String payload) {

		log.debug("Received raw order event [key={}]: {}", key, payload);

		OrderEvent event;
		try {
			event = jsonMapper.readValue(payload, OrderEvent.class);
		} catch (JacksonException ex) {
			log.error("Failed to parse order event JSON [key={}]: {}", key, ex.getMessage());
			throw ex; // Caught by DefaultErrorHandler -> sent straight to order-events.DLT
		}

		notificationService.processOrderEvent(event);
	}
}
