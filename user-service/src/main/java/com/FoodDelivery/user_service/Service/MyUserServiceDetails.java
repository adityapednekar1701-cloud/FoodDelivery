package com.FoodDelivery.user_service.Service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.FoodDelivery.user_service.Model.Users;
import com.FoodDelivery.user_service.Repo.UsersRepo;

@Service
public class MyUserServiceDetails implements UserDetailsService {

	private final UsersRepo repo;

	public MyUserServiceDetails(UsersRepo repo) {
		this.repo = repo;
	}

	@Override
	public UserDetails loadUserByUsername(String userEmail) throws UsernameNotFoundException {
		Users user = repo.findByUserEmail(userEmail);

		if (user == null) {
			throw new UsernameNotFoundException("UserEmail not found");
		}

		return new UserPrincipal(user);
	}
}
