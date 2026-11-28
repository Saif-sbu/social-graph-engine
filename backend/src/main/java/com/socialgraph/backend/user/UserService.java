package com.socialgraph.backend.user;

import java.util.List;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

	/** Name of the unique index on lower(email) in V1__create_users_and_friendships.sql. */
	static final String EMAIL_UNIQUE_CONSTRAINT = "users_email_lower_key";

	private static final Sort BY_NAME = Sort.by("name").and(Sort.by("id"));

	private final UserRepository userRepository;

	public UserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional
	public UserResponse create(CreateUserRequest request) {
		// Fast path: a clear error in the common case.
		if (userRepository.existsByEmailIgnoreCase(request.email())) {
			throw new DuplicateEmailException(request.email());
		}
		try {
			// saveAndFlush makes the INSERT run now, inside this try block, instead
			// of at commit time after the method has returned.
			User saved = userRepository.saveAndFlush(new User(request.name(), request.email()));
			return UserResponse.from(saved);
		} catch (DataIntegrityViolationException ex) {
			// Race: another request inserted the same email between our check and
			// our insert. The unique index is the real guarantee; the check above
			// is only an optimisation. Map only *that* constraint; anything else
			// is a genuine bug and should surface as a 500.
			if (violates(ex, EMAIL_UNIQUE_CONSTRAINT)) {
				throw new DuplicateEmailException(request.email(), ex);
			}
			throw ex;
		}
	}

	public List<UserResponse> findAll() {
		return userRepository.findAll(BY_NAME).stream().map(UserResponse::from).toList();
	}

	public UserResponse findById(long id) {
		return UserResponse.from(getUser(id));
	}

	/** Friendships of this user are removed by ON DELETE CASCADE in the database. */
	@Transactional
	public void delete(long id) {
		userRepository.delete(getUser(id));
	}

	private User getUser(long id) {
		return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
	}

	private static boolean violates(Throwable ex, String constraintName) {
		for (Throwable t = ex; t != null; t = t.getCause()) {
			if (t instanceof ConstraintViolationException cve
					&& constraintName.equalsIgnoreCase(cve.getConstraintName())) {
				return true;
			}
		}
		return false;
	}

}
