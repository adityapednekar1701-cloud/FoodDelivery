package com.FoodDelivery.order_service.Config;

import java.util.function.Predicate;

import feign.FeignException;

public class PaymentFailurePredicate implements Predicate<Throwable> {
	@Override
	public boolean test(Throwable t) {
		if (t instanceof FeignException fe) {
			int s = fe.status();
			return s < 400 || s >= 500; // 4xx = business errors, not counted; 5xx and timeouts (-1) are
		}
		return true;
	}
}
