package com.plantheweek.accounts.internal.mapper;

import org.springframework.stereotype.Component;

import com.plantheweek.accounts.internal.dto.UserResponse;
import com.plantheweek.accounts.internal.entity.User;

@Component
public class UserMapper {

	public UserResponse toResponse(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName());
	}
}
