package com.socialgraph.backend.friendship;

import java.util.List;

import com.socialgraph.backend.user.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface FriendshipRepository extends JpaRepository<Friendship, FriendshipId> {

	/** Ids of everyone {@code userId} is friends with. Uses only the friendships table. */
	@Query("select f.id.friendId from Friendship f where f.id.userId = :userId order by f.id.friendId")
	List<Long> findFriendIds(@Param("userId") Long userId);

	/** Friends of {@code userId} as full User rows, in one query (join to users). */
	@Query("select f.friend from Friendship f where f.id.userId = :userId order by f.friend.name, f.friend.id")
	List<User> findFriends(@Param("userId") Long userId);

	/**
	 * Deletes the friendship between two users in both directions.
	 * @return number of rows deleted: 2 normally, 0 if they were not friends
	 */
	@Modifying
	@Transactional
	@Query("""
			delete from Friendship f
			where (f.id.userId = :a and f.id.friendId = :b)
			   or (f.id.userId = :b and f.id.friendId = :a)
			""")
	int deletePair(@Param("a") Long a, @Param("b") Long b);

}
