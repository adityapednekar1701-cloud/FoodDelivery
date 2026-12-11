package com.FoodDelivery.user_service.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.FoodDelivery.user_service.Dto.LoginRequest;
import com.FoodDelivery.user_service.Dto.LoginResponse;
import com.FoodDelivery.user_service.Dto.RegisterRequest;
import com.FoodDelivery.user_service.Dto.UserResponse;
import com.FoodDelivery.user_service.Service.UserService;

import jakarta.validation.Valid;

@RestController
public class UsersController {

	private final UserService service;

	public UsersController(UserService service) {
		this.service = service;
	}

	@PostMapping("/auth/register")
	public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
		service.registerUser(request);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}

	@PostMapping("/auth/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
		LoginResponse response = service.login(request);
		return ResponseEntity.ok(response);
	}

	// A user can only ever read their own profile
	@GetMapping("/users/me")
	public ResponseEntity<UserResponse> me(Authentication auth) {
		return ResponseEntity.ok(UserResponse.from(service.getByEmail(auth.getName())));
	}
}
