package com.FoodDelivery.restaurant_service.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.FoodDelivery.restaurant_service.Dto.RestaurantRequest;
import com.FoodDelivery.restaurant_service.Dto.RestaurantResponse;
import com.FoodDelivery.restaurant_service.Service.RestaurantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

	private final RestaurantService service;

	public RestaurantController(RestaurantService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody RestaurantRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.createRestaurant(request));
	}

	@GetMapping
	public List<RestaurantResponse> list(@RequestParam(required = false) String city,
			@RequestParam(required = false) String cuisine) {
		return service.getRestaurants(city, cuisine);
	}

	@GetMapping("/{id}")
	public RestaurantResponse get(@PathVariable Long id) {
		return service.getRestaurant(id);
	}

	@PutMapping("/{id}")
	public RestaurantResponse update(@PathVariable Long id, @Valid @RequestBody RestaurantRequest request) {
		return service.updateRestaurant(id, request);
	}

	@PatchMapping("/{id}/status")
	public RestaurantResponse changeStatus(@PathVariable Long id, @RequestParam boolean open) {
		return service.changeRestaurantStatus(id, open);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		service.deleteRestaurant(id);
		return ResponseEntity.noContent().build();
	}
}