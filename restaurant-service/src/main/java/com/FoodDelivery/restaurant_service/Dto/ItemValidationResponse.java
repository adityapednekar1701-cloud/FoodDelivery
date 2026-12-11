package com.FoodDelivery.restaurant_service.Dto;

import java.math.BigDecimal;

public record ItemValidationResponse(Long itemId, String name, BigDecimal price, boolean available) {

}
