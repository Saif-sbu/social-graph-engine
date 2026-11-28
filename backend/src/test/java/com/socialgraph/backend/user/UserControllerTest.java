package com.socialgraph.backend.user;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(UserController.class)
class UserControllerTest {

	private static final Instant CREATED = Instant.parse("2026-11-27T10:15:30Z");
	private static final UserResponse ANN = new UserResponse(1L, "Ann", "ann@example.com", CREATED);
	private static final UserResponse BOB = new UserResponse(2L, "Bob", "bob@example.com", CREATED);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	private ResultActions postJson(String body) throws Exception {
		return mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	// ---- POST /api/users ---------------------------------------------------

	@Test
	void createReturns201WithLocationAndBody() throws Exception {
		given(userService.create(any())).willReturn(ANN);

		postJson("""
				{"name": "  Ann  ", "email": " ann@example.com "}
				""")
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", "http://localhost/api/users/1"))
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("Ann"))
			.andExpect(jsonPath("$.email").value("ann@example.com"))
			.andExpect(jsonPath("$.createdAt").value("2026-11-27T10:15:30Z"));

		// Name and email reach the service already trimmed.
		verify(userService).create(new CreateUserRequest("Ann", "ann@example.com"));
	}

	@Test
	void createIgnoresClientSuppliedId() throws Exception {
		given(userService.create(any())).willReturn(ANN);

		postJson("""
				{"id": 999, "name": "Ann", "email": "ann@example.com"}
				""")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(1));
	}

	@Test
	void createWithInvalidFieldsReturns400ListingEachField() throws Exception {
		postJson("""
				{"name": "   ", "email": "not-an-email"}
				""")
			.andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.title").value("Validation failed"))
			.andExpect(jsonPath("$.instance").value("/api/users"))
			.andExpect(jsonPath("$.errors", hasSize(2)))
			.andExpect(jsonPath("$.errors[0].field").value("email"))
			.andExpect(jsonPath("$.errors[0].message").value("must be a well-formed email address"))
			.andExpect(jsonPath("$.errors[1].field").value("name"))
			.andExpect(jsonPath("$.errors[1].message").value("must not be blank"))
			.andExpect(jsonPath("$.trace").doesNotExist());

		verify(userService, never()).create(any());
	}

	@Test
	void createWithMissingFieldsReturns400() throws Exception {
		postJson("{}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[*].field", hasSize(2)));
	}

	@Test
	void createWithTooLongNameReturns400() throws Exception {
		String name = "a".repeat(101);
		postJson("{\"name\": \"" + name + "\", \"email\": \"ann@example.com\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors", hasSize(1)))
			.andExpect(jsonPath("$.errors[0].field").value("name"))
			.andExpect(jsonPath("$.errors[0].message").value("size must be between 0 and 100"));
	}

	@Test
	void nameLengthIsCheckedAfterTrimming() throws Exception {
		given(userService.create(any())).willReturn(ANN);
		String name = "  " + "a".repeat(100) + "  ";
		postJson("{\"name\": \"" + name + "\", \"email\": \"ann@example.com\"}")
			.andExpect(status().isCreated());
	}

	@Test
	void createWithMalformedJsonReturns400WithoutInternals() throws Exception {
		postJson("{\"name\": \"Ann\", ")
			.andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.title").value("Malformed request body"))
			.andExpect(jsonPath("$.detail").value("Request body is missing or is not valid JSON"))
			.andExpect(content().string(not(containsString("jackson"))));

		verify(userService, never()).create(any());
	}

	@Test
	void createWithDuplicateEmailReturns409() throws Exception {
		given(userService.create(any())).willThrow(new DuplicateEmailException("ann@example.com"));

		postJson("""
				{"name": "Ann", "email": "ann@example.com"}
				""")
			.andExpect(status().isConflict())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.title").value("Email already in use"))
			.andExpect(jsonPath("$.detail").value("A user with email 'ann@example.com' already exists"));
	}

	// ---- GET /api/users ----------------------------------------------------

	@Test
	void findAllReturnsList() throws Exception {
		given(userService.findAll()).willReturn(List.of(ANN, BOB));

		mockMvc.perform(get("/api/users"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].name").value("Ann"))
			.andExpect(jsonPath("$[1].name").value("Bob"));
	}

	@Test
	void findAllReturnsEmptyList() throws Exception {
		given(userService.findAll()).willReturn(List.of());

		mockMvc.perform(get("/api/users"))
			.andExpect(status().isOk())
			.andExpect(content().json("[]"));
	}

	// ---- GET /api/users/{id} -----------------------------------------------

	@Test
	void findByIdReturns200() throws Exception {
		given(userService.findById(1L)).willReturn(ANN);

		mockMvc.perform(get("/api/users/1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.name").value("Ann"));
	}

	@Test
	void findByIdReturns404WhenMissing() throws Exception {
		given(userService.findById(42L)).willThrow(new UserNotFoundException(42L));

		mockMvc.perform(get("/api/users/42"))
			.andExpect(status().isNotFound())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(404))
			.andExpect(jsonPath("$.title").value("User not found"))
			.andExpect(jsonPath("$.detail").value("User 42 not found"))
			.andExpect(jsonPath("$.instance").value("/api/users/42"));
	}

	@Test
	void findByNonNumericIdReturns400() throws Exception {
		mockMvc.perform(get("/api/users/abc"))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

	// ---- DELETE /api/users/{id} --------------------------------------------

	@Test
	void deleteReturns204() throws Exception {
		mockMvc.perform(delete("/api/users/1"))
			.andExpect(status().isNoContent())
			.andExpect(content().string(""));

		verify(userService).delete(1L);
	}

	@Test
	void deleteReturns404WhenMissing() throws Exception {
		willThrow(new UserNotFoundException(42L)).given(userService).delete(42L);

		mockMvc.perform(delete("/api/users/42"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("User 42 not found"));
	}

	// ---- Spring MVC's built-in errors ----------------------------------------

	@Test
	void unsupportedMethodReturns405ProblemDetailWithInstance() throws Exception {
		mockMvc.perform(put("/api/users/1"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.instance").value("/api/users/1"));
	}

	// ---- unexpected errors ---------------------------------------------------

	@Test
	void unexpectedErrorReturns500WithoutDetails() throws Exception {
		given(userService.findAll()).willThrow(new IllegalStateException("secret internal detail"));

		mockMvc.perform(get("/api/users"))
			.andExpect(status().isInternalServerError())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
			.andExpect(content().string(not(containsString("secret"))))
			.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

}
