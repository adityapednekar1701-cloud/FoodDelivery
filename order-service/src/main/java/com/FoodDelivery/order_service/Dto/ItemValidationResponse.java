package com.FoodDelivery.order_service.Dto;

import java.math.BigDecimal;

public record ItemValidationResponse(Long itemId, String name, BigDecimal price, boolean available) {

}
