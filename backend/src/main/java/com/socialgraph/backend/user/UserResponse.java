package com.socialgraph.backend.user;

import java.time.Instant;

/** What the API returns for a user. Decoupled from the {@link User} entity. */
public record UserResponse(Long id, String name, String email, Instant createdAt) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
	}

}
