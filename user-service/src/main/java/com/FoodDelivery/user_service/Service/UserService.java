package com.FoodDelivery.user_service.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.FoodDelivery.user_service.Dto.LoginRequest;
import com.FoodDelivery.user_service.Dto.LoginResponse;
import com.FoodDelivery.user_service.Dto.RegisterRequest;
import com.FoodDelivery.user_service.Model.Users;
import com.FoodDelivery.user_service.Model.Users.Role;
import com.FoodDelivery.user_service.Repo.UsersRepo;
import com.FoodDelivery.user_service.Exception.ResourceNotFoundException;
import com.FoodDelivery.user_service.Exception.UserConflictException;
import com.FoodDelivery.user_service.Exception.InvalidCredentialsException;

@Service
public class UserService {

	private final UsersRepo repo;
	private final JwtService jwtService;
	private final Clock clock;
	private final AuthenticationManager authManager;
	private final PasswordEncoder passwordEncoder;

	public UserService(UsersRepo repo, JwtService jwtService, Clock clock, AuthenticationManager authManager,
			PasswordEncoder passwordEncoder) {
		this.repo = repo;
		this.jwtService = jwtService;
		this.clock = clock;
		this.authManager = authManager;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public Users getByEmail(String email) {
		Users user = repo.findByUserEmail(email);
		if (user == null) {
			throw new ResourceNotFoundException("User not found");
		}
		return user;
	}

	@Transactional
	public void registerUser(RegisterRequest request) {
		String normalizedMail = request.userEmail().trim().toLowerCase(Locale.ROOT);
		if (repo.existsByUserEmail(normalizedMail)) {
			throw new UserConflictException("Email already registered");
		}

		Users user = new Users();
		user.setUserName(request.userName());
		user.setUserEmail(normalizedMail);
		user.setRole(Role.CUSTOMER);
		user.setUserPassword(passwordEncoder.encode(request.userPassword()));
		user.setCreatedAt(Instant.now(clock));
		repo.save(user);
	}

	public LoginResponse login(LoginRequest request) {
		String normalizedMail = request.userEmail().trim().toLowerCase(Locale.ROOT);

		try {
			Authentication authenticate = authManager
					.authenticate(new UsernamePasswordAuthenticationToken(normalizedMail, request.userPassword()));

			if (authenticate.isAuthenticated()) {
				Users user = ((UserPrincipal) authenticate.getPrincipal()).getUser();
				String token = jwtService.generateToken(user);
				return LoginResponse.from(token);
			}
		} catch (AuthenticationException e) {
			// wrong username or password: fall through to clean 401
		}
		throw new InvalidCredentialsException("Invalid username or password");
	}
}
