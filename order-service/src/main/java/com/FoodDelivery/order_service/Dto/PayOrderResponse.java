package com.FoodDelivery.order_service.Dto;

public record PayOrderResponse(OrderResponse order, String paymentStatus, String failureReason) {
}