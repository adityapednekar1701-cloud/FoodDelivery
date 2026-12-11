package com.FoodDelivery.order_service.Client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.FoodDelivery.order_service.Dto.ItemValidationResponse;
import com.FoodDelivery.order_service.Dto.ValidateItemsRequest;

@FeignClient(name = "RESTAURANT-SERVICE")
public interface RestaurantClient {

	@PostMapping("/api/menu-items/validate")
	List<ItemValidationResponse> validateItems(@RequestBody ValidateItemsRequest validateItemsRequest);

}
