package com.FoodDelivery.restaurant_service.Repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.FoodDelivery.restaurant_service.Model.MenuItem;

@Repository
public interface MenuItemRepo extends JpaRepository<MenuItem, Long> {
	List<MenuItem> findByRestaurantId(Long restaurantId);
}