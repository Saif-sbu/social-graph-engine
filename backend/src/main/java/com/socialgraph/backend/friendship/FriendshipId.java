package com.socialgraph.backend.friendship;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Composite primary key of {@link Friendship}: (user_id, friend_id). */
@Embeddable
public class FriendshipId implements Serializable {

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "friend_id", nullable = false)
	private Long friendId;

	protected FriendshipId() {
		// required by JPA
	}

	public FriendshipId(Long userId, Long friendId) {
		this.userId = userId;
		this.friendId = friendId;
	}

	public Long getUserId() {
		return userId;
	}

	public Long getFriendId() {
		return friendId;
	}

	// Composite keys are always fully assigned before persist, so value-based
	// equals/hashCode on both fields is correct and required by JPA.
	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof FriendshipId other)) {
			return false;
		}
		return Objects.equals(userId, other.userId) && Objects.equals(friendId, other.friendId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(userId, friendId);
	}

	@Override
	public String toString() {
		return userId + "->" + friendId;
	}

}
