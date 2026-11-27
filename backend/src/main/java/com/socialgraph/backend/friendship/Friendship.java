package com.socialgraph.backend.friendship;

import java.time.Instant;

import com.socialgraph.backend.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * One directed edge user -> friend. A friendship between A and B is stored as
 * two rows (A->B and B->A); callers must create and delete both together.
 */
@Entity
@Table(name = "friendships")
public class Friendship {

	@EmbeddedId
	private FriendshipId id;

	// @MapsId: these associations share the key columns, so user_id/friend_id
	// are mapped once (by the id) and the User objects are filled in from them.
	@MapsId("userId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@MapsId("friendId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "friend_id")
	private User friend;

	@Generated(event = EventType.INSERT)
	@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	protected Friendship() {
		// required by JPA
	}

	/** Both users must already be saved (non-null ids). */
	public Friendship(User user, User friend) {
		this.id = new FriendshipId(user.getId(), friend.getId());
		this.user = user;
		this.friend = friend;
	}

	public FriendshipId getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public User getFriend() {
		return friend;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	// The id is assigned in the constructor, before persist, so it can be used
	// directly: unlike User, there is no "id is null until saved" problem.
	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Friendship other)) {
			return false;
		}
		return id != null && id.equals(other.getId());
	}

	@Override
	public int hashCode() {
		return Friendship.class.hashCode();
	}

}
