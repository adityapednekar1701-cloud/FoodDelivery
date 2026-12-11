package com.FoodDelivery.user_service.Repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.FoodDelivery.user_service.Model.Users;

@Repository
public interface UsersRepo extends JpaRepository<Users, Long> {

	Users findByUserEmail(String email);

	boolean existsByUserEmail(String email);
}
