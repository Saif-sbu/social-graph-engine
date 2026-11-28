package com.socialgraph.backend.user;

/** No user exists with the given id. Mapped to 404 by the global error handler. */
public class UserNotFoundException extends RuntimeException {

	private final long userId;

	public UserNotFoundException(long userId) {
		super("User " + userId + " not found");
		this.userId = userId;
	}

	public long getUserId() {
		return userId;
	}

}
