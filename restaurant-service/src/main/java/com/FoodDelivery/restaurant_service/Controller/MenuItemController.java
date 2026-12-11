package com.FoodDelivery.restaurant_service.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.FoodDelivery.restaurant_service.Dto.ItemValidationResponse;
import com.FoodDelivery.restaurant_service.Dto.MenuItemRequest;
import com.FoodDelivery.restaurant_service.Dto.MenuItemResponse;
import com.FoodDelivery.restaurant_service.Dto.ValidateItemsRequest;
import com.FoodDelivery.restaurant_service.Service.RestaurantService;

import jakarta.validation.Valid;

@RestController
public class MenuItemController {

	private final RestaurantService service;

	public MenuItemController(RestaurantService service) {
		this.service = service;
	}

	@PostMapping("/api/restaurants/{restaurantId}/menu-items")
	public ResponseEntity<MenuItemResponse> addMenuItem(@PathVariable Long restaurantId,
			@Valid @RequestBody MenuItemRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.addMenuItem(restaurantId, request));
	}

	@GetMapping("/api/restaurants/{restaurantId}/menu-items")
	public List<MenuItemResponse> getFullMenu(@PathVariable Long restaurantId) {
		return service.getFullMenu(restaurantId);
	}

	@GetMapping("/api/menu-items/{id}")
	public MenuItemResponse getMenuItem(@PathVariable Long id) {
		return service.getMenuItem(id);
	}

	@PutMapping("/api/menu-items/{id}")
	public MenuItemResponse updateItem(@PathVariable Long id, @Valid @RequestBody MenuItemRequest request) {
		return service.updateItem(id, request);
	}

	@PatchMapping("/api/menu-items/{id}/availability")
	public MenuItemResponse changeAvailability(@PathVariable Long id, @RequestParam boolean available) {
		return service.changeMenuItemStatus(id, available);
	}

	@DeleteMapping("/api/menu-items/{id}")
	public ResponseEntity<Void> removeItem(@PathVariable Long id) {
		service.removeItem(id);
		return ResponseEntity.noContent().build();
	}
	
	@PostMapping("/api/menu-items/validate")
	public List<ItemValidationResponse> validateItems(@Valid @RequestBody ValidateItemsRequest request) {
		return service.validateItems(request);
	}
}