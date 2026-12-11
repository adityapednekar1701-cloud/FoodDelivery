package com.FoodDelivery.payment_service.Processor;

public record PaymentResult(boolean success, String failureReason) {
}
