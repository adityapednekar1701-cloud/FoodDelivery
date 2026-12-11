package com.FoodDelivery.order_service.Model;

public enum OrderStatus {
	PLACED, PAID, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

	public boolean canMoveTo(OrderStatus next) {
		return switch (this) {
		case PLACED -> next == PAID || next == CANCELLED;
		case PAID -> next == PREPARING || next == CANCELLED;
		case PREPARING -> next == OUT_FOR_DELIVERY;
		case OUT_FOR_DELIVERY -> next == DELIVERED;
		case DELIVERED, CANCELLED -> false;
		};
	}
}
