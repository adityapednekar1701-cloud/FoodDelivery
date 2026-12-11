package com.FoodDelivery.user_service.Service;

import java.util.Collection;
import java.util.Collections;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.FoodDelivery.user_service.Model.Users;

public class UserPrincipal implements UserDetails {

	private final Users user;

	public UserPrincipal(Users user) {
		this.user = user;
	}

	// Exposed so UserService.login() can put userId and role into the JWT
	public Users getUser() {
		return user;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return Collections.singleton(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
	}

	@Override
	public @Nullable String getPassword() {
		return user.getUserPassword();
	}

	@Override
	public String getUsername() {
		return user.getUserEmail();
	}
}
