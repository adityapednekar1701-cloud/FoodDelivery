package com.FoodDelivery.restaurant_service.Service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.FoodDelivery.restaurant_service.Dto.ItemValidationResponse;
import com.FoodDelivery.restaurant_service.Dto.MenuItemRequest;
import com.FoodDelivery.restaurant_service.Dto.MenuItemResponse;
import com.FoodDelivery.restaurant_service.Dto.RestaurantRequest;
import com.FoodDelivery.restaurant_service.Dto.RestaurantResponse;
import com.FoodDelivery.restaurant_service.Dto.ValidateItemsRequest;
import com.FoodDelivery.restaurant_service.Model.MenuItem;
import com.FoodDelivery.restaurant_service.Model.Restaurant;
import com.FoodDelivery.restaurant_service.Repo.MenuItemRepo;
import com.FoodDelivery.restaurant_service.Repo.RestaurantRepo;
import com.FoodDelivery.restaurant_service.exception.ResourceNotFoundException;
import com.FoodDelivery.restaurant_service.exception.RestaurantClosedException;

import jakarta.validation.Valid;

@Service
@Transactional
public class RestaurantService {

	private final RestaurantRepo restaurantRepo;
	private final MenuItemRepo menuItemRepo;

	public RestaurantService(RestaurantRepo restaurantRepo, MenuItemRepo menuItemRepo) {
		this.restaurantRepo = restaurantRepo;
		this.menuItemRepo = menuItemRepo;
	}

	// ---------- Restaurant ----------

	public RestaurantResponse createRestaurant(RestaurantRequest req) {
		Restaurant r = new Restaurant();
		r.setName(req.name());
		r.setCuisine(req.cuisine());
		r.setCity(req.city());
		r.setAddress(req.address());
		r.setOpen(false);
		r.setImageUrl(req.imageUrl());
		r.setCreatedAt(LocalDateTime.now());
		return toResponse(restaurantRepo.save(r));
	}

	@Transactional(readOnly = true)
	public List<RestaurantResponse> getRestaurants(String city, String cuisine) {
		return restaurantRepo.search(city, cuisine).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public RestaurantResponse getRestaurant(Long id) {
		return toResponse(findRestaurant(id));
	}

	public RestaurantResponse updateRestaurant(Long id, RestaurantRequest req) {
		Restaurant r = findRestaurant(id);
		r.setName(req.name());
		r.setCuisine(req.cuisine());
		r.setCity(req.city());
		r.setAddress(req.address());
		r.setImageUrl(req.imageUrl());
		return toResponse(r); // managed entity, flushed on commit
	}

	public RestaurantResponse changeRestaurantStatus(Long id, boolean open) {
		Restaurant r = findRestaurant(id);
		r.setOpen(open);
		return toResponse(r);
	}

	public void deleteRestaurant(Long id) {
		restaurantRepo.delete(findRestaurant(id));
	}

	// ---------- Menu items ----------

	public MenuItemResponse addMenuItem(Long restaurantId, MenuItemRequest req) {
		Restaurant restaurant = findRestaurant(restaurantId);
		MenuItem item = new MenuItem();
		item.setName(req.name());
		item.setDescription(req.description());
		item.setPrice(req.price());
		item.setVeg(req.veg());
		item.setAvailable(true);
		item.setImageUrl(req.imageUrl());
		item.setRestaurant(restaurant);
		return toResponse(menuItemRepo.save(item));
	}

	@Transactional(readOnly = true)
	public List<MenuItemResponse> getFullMenu(Long restaurantId) {
		findRestaurant(restaurantId); // 404 if restaurant doesn't exist
		return menuItemRepo.findByRestaurantId(restaurantId).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public MenuItemResponse getMenuItem(Long id) {
		return toResponse(findItem(id));
	}

	public MenuItemResponse updateItem(Long id, MenuItemRequest req) {
		MenuItem item = findItem(id);
		item.setName(req.name());
		item.setDescription(req.description());
		item.setPrice(req.price());
		item.setVeg(req.veg());
		item.setImageUrl(req.imageUrl());
		return toResponse(item);
	}

	public MenuItemResponse changeMenuItemStatus(Long id, boolean available) {
		MenuItem item = findItem(id);
		item.setAvailable(available);
		return toResponse(item);
	}

	public void removeItem(Long id) {
		menuItemRepo.delete(findItem(id));
	}

	// ---------- helpers ----------

	private Restaurant findRestaurant(Long id) {
		return restaurantRepo.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant not found: " + id));
	}

	private MenuItem findItem(Long id) {
		return menuItemRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + id));
	}

	private RestaurantResponse toResponse(Restaurant r) {
		return new RestaurantResponse(r.getId(), r.getName(), r.getCuisine(), r.getCity(), r.getAddress(), r.isOpen(),
				r.getImageUrl());
	}

	private MenuItemResponse toResponse(MenuItem m) {
		return new MenuItemResponse(m.getId(), m.getRestaurant().getId(), m.getName(), m.getDescription(), m.getPrice(),
				m.isVeg(), m.isAvailable(), m.getImageUrl());
	}

	@Transactional(readOnly = true)
	public List<ItemValidationResponse> validateItems(ValidateItemsRequest request) {
		Restaurant restaurant = findRestaurant(request.restaurantId());

		if (!restaurant.isOpen()) {
			throw new RestaurantClosedException("Restaurant is currently closed: " + restaurant.getName());
		}

		List<Long> uniqueIds = request.itemIds().stream().distinct().toList();
		List<MenuItem> items = menuItemRepo.findAllById(uniqueIds);

		if (items.size() != uniqueIds.size()) {
			throw new ResourceNotFoundException("One or more menu items were not found");
		}

		for (MenuItem item : items) {
			if (!item.getRestaurant().getId().equals(restaurant.getId())) {
				throw new ResourceNotFoundException(
						"Menu item " + item.getId() + " does not belong to restaurant " + restaurant.getId());
			}
		}

		return items.stream().map(
				item -> new ItemValidationResponse(item.getId(), item.getName(), item.getPrice(), item.isAvailable()))
				.toList();
	}

}