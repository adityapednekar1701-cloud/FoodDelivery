package com.FoodDelivery.payment_service.Processor;

import java.math.BigDecimal;
import com.FoodDelivery.payment_service.Model.PaymentMethod;

public interface PaymentProcessor {
	PaymentResult process(BigDecimal amount, PaymentMethod method);
}
