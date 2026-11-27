package com.socialgraph.backend.user;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 255)
	private String email;

	// Set by the database default now(); Hibernate reads it back after insert.
	@Generated(event = EventType.INSERT)
	@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	protected User() {
		// required by JPA
	}

	public User(String name, String email) {
		this.name = name;
		this.email = email;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	/**
	 * Two Users are equal only if both have been saved and share the same id.
	 * An unsaved User (id == null) is equal only to itself.
	 * {@code instanceof} and {@code getId()} (not {@code other.id}) keep this
	 * correct when {@code o} is a Hibernate lazy proxy, which is a subclass
	 * whose fields are not populated.
	 */
	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof User other)) {
			return false;
		}
		return id != null && id.equals(other.getId());
	}

	/**
	 * Constant per class, so the hash does not change when the id is assigned
	 * on save. A User put in a HashSet before saving can still be found after.
	 */
	@Override
	public int hashCode() {
		return User.class.hashCode();
	}

	@Override
	public String toString() {
		return "User{id=" + id + ", name='" + name + "', email='" + email + "'}";
	}

}
