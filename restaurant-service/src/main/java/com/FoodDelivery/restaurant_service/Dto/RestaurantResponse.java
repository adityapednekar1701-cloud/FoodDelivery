package com.FoodDelivery.restaurant_service.Dto;

public record RestaurantResponse(Long id, String name, String cuisine, String city, String address, boolean open,
		String imageUrl) {
}
