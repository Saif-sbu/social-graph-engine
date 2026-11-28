package com.socialgraph.backend.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/users. The id and createdAt are set by the
 * database, so the client cannot send them.
 */
public record CreateUserRequest(

		@NotBlank
		@Size(max = 100)
		String name,

		@NotBlank
		@Email
		@Size(max = 255)
		String email) {

	/**
	 * Runs when Jackson builds the record, before validation. So "   " becomes
	 * "" and fails @NotBlank, and @Size checks the trimmed length.
	 */
	public CreateUserRequest {
		name = name == null ? null : name.strip();
		email = email == null ? null : email.strip();
	}

}
