package com.FoodDelivery.order_service.Dto;

public final class OrderEventType {
	public static final String ORDER_PLACED = "ORDER_PLACED";
	public static final String ORDER_PAID = "ORDER_PAID";
	public static final String ORDER_CANCELLED = "ORDER_CANCELLED";

	private OrderEventType() {
	}
}