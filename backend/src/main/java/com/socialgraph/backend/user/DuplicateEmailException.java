package com.socialgraph.backend.user;

/**
 * A user with this email already exists (case-insensitive).
 * Mapped to 409 Conflict by the global error handler.
 */
public class DuplicateEmailException extends RuntimeException {

	private final String email;

	public DuplicateEmailException(String email) {
		super("A user with email '" + email + "' already exists");
		this.email = email;
	}

	public DuplicateEmailException(String email, Throwable cause) {
		super("A user with email '" + email + "' already exists", cause);
		this.email = email;
	}

	public String getEmail() {
		return email;
	}

}
