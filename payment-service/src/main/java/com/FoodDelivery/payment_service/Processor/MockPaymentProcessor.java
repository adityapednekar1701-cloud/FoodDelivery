package com.FoodDelivery.payment_service.Processor;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.FoodDelivery.payment_service.Model.PaymentMethod;

@Component
public class MockPaymentProcessor implements PaymentProcessor {

	private final long maxDelayMs;
	private final double failureRate;

	public MockPaymentProcessor(@Value("${payment.mock.max-delay-ms:200}") long maxDelayMs,
			@Value("${payment.mock.failure-rate:0.0}") double failureRate) {
		this.maxDelayMs = maxDelayMs;
		this.failureRate = failureRate;
	}

	@Override
	public PaymentResult process(BigDecimal amount, PaymentMethod method) {
		simulateDelay();

		if (ThreadLocalRandom.current().nextDouble() < failureRate) {
			return new PaymentResult(false, "Insufficient funds");
		}
		return new PaymentResult(true, null);
	}

	private void simulateDelay() {
		if (maxDelayMs <= 0) {
			return;
		}
		try {
			long delay = ThreadLocalRandom.current().nextLong(maxDelayMs + 1);
			Thread.sleep(delay);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
