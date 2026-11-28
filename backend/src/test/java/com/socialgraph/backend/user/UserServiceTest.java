package com.socialgraph.backend.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	private static final Instant CREATED = Instant.parse("2026-11-27T10:15:30Z");

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private UserService userService;

	/** A User as if loaded from the database (id and createdAt are DB-generated). */
	private static User savedUser(long id, String name, String email) {
		User user = new User(name, email);
		ReflectionTestUtils.setField(user, "id", id);
		ReflectionTestUtils.setField(user, "createdAt", CREATED);
		return user;
	}

	/** What Spring throws when Postgres rejects an INSERT on the given constraint. */
	private static DataIntegrityViolationException integrityViolation(String constraint) {
		var cause = new ConstraintViolationException("duplicate key value",
				new SQLException("duplicate key value", "23505"), constraint);
		return new DataIntegrityViolationException("could not execute statement", cause);
	}

	// ---- create ------------------------------------------------------------

	@Test
	void createSavesAndReturnsResponse() {
		given(userRepository.existsByEmailIgnoreCase("ann@example.com")).willReturn(false);
		given(userRepository.saveAndFlush(any())).willReturn(savedUser(1L, "Ann", "ann@example.com"));

		UserResponse response = userService.create(new CreateUserRequest("Ann", "ann@example.com"));

		assertThat(response).isEqualTo(new UserResponse(1L, "Ann", "ann@example.com", CREATED));
		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).saveAndFlush(captor.capture());
		assertThat(captor.getValue().getId()).isNull();
		assertThat(captor.getValue().getName()).isEqualTo("Ann");
		assertThat(captor.getValue().getEmail()).isEqualTo("ann@example.com");
	}

	@Test
	void createRejectsExistingEmailWithoutSaving() {
		given(userRepository.existsByEmailIgnoreCase("ANN@example.com")).willReturn(true);

		assertThatThrownBy(() -> userService.create(new CreateUserRequest("Ann", "ANN@example.com")))
			.isInstanceOf(DuplicateEmailException.class)
			.hasMessage("A user with email 'ANN@example.com' already exists");

		verify(userRepository, never()).saveAndFlush(any());
	}

	@Test
	void createMapsConcurrentInsertOfSameEmailToDuplicateEmail() {
		// The pre-check passes, but another request inserts the same email
		// before ours, so the unique index rejects our INSERT.
		given(userRepository.existsByEmailIgnoreCase("ann@example.com")).willReturn(false);
		given(userRepository.saveAndFlush(any()))
			.willThrow(integrityViolation(UserService.EMAIL_UNIQUE_CONSTRAINT));

		assertThatThrownBy(() -> userService.create(new CreateUserRequest("Ann", "ann@example.com")))
			.isInstanceOf(DuplicateEmailException.class)
			.hasCauseInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void createDoesNotHideOtherIntegrityViolations() {
		given(userRepository.existsByEmailIgnoreCase("ann@example.com")).willReturn(false);
		DataIntegrityViolationException other = integrityViolation("some_other_constraint");
		given(userRepository.saveAndFlush(any())).willThrow(other);

		assertThatThrownBy(() -> userService.create(new CreateUserRequest("Ann", "ann@example.com")))
			.isSameAs(other);
	}

	// ---- findAll -----------------------------------------------------------

	@Test
	void findAllSortsByNameThenId() {
		given(userRepository.findAll(any(Sort.class))).willReturn(List.of(
				savedUser(2L, "Ann", "ann@example.com"), savedUser(1L, "Bob", "bob@example.com")));

		List<UserResponse> result = userService.findAll();

		assertThat(result).extracting(UserResponse::name).containsExactly("Ann", "Bob");
		ArgumentCaptor<Sort> sort = ArgumentCaptor.forClass(Sort.class);
		verify(userRepository).findAll(sort.capture());
		assertThat(sort.getValue()).isEqualTo(Sort.by("name").and(Sort.by("id")));
	}

	// ---- findById ----------------------------------------------------------

	@Test
	void findByIdReturnsResponse() {
		given(userRepository.findById(1L)).willReturn(Optional.of(savedUser(1L, "Ann", "ann@example.com")));

		assertThat(userService.findById(1L).name()).isEqualTo("Ann");
	}

	@Test
	void findByIdThrowsNotFound() {
		given(userRepository.findById(42L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> userService.findById(42L))
			.isInstanceOf(UserNotFoundException.class)
			.hasMessage("User 42 not found");
	}

	// ---- delete ------------------------------------------------------------

	@Test
	void deleteRemovesExistingUser() {
		User ann = savedUser(1L, "Ann", "ann@example.com");
		given(userRepository.findById(1L)).willReturn(Optional.of(ann));

		userService.delete(1L);

		verify(userRepository).delete(ann);
	}

	@Test
	void deleteThrowsNotFoundAndDeletesNothing() {
		given(userRepository.findById(42L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> userService.delete(42L)).isInstanceOf(UserNotFoundException.class);

		verify(userRepository, never()).delete(any());
	}

}
