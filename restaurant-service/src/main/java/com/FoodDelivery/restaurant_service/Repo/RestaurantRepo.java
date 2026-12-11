package com.FoodDelivery.restaurant_service.Repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.FoodDelivery.restaurant_service.Model.Restaurant;

@Repository
public interface RestaurantRepo extends JpaRepository<Restaurant, Long> {

	@Query("""
			select r from Restaurant r
			where (:city is null or lower(r.city) = lower(:city))
			  and (:cuisine is null or lower(r.cuisine) = lower(:cuisine))
			""")
	List<Restaurant> search(@Param("city") String city, @Param("cuisine") String cuisine);
}