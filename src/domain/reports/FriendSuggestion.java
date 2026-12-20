package domain.reports;

import domain.User;

/**
 * Represents a friend recommendation for the current user along with the number of mutual friends (R3).
 *
 * @param suggestedUser      the recommended {@link User} (friend of a friend, not yet connected)
 * @param mutualFriendsCount the number of mutual friends shared with the current user
 */
public record FriendSuggestion(
        User suggestedUser,
        long mutualFriendsCount
) {}