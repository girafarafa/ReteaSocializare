package domain.reports;

import domain.FriendRequestStatus;

/**
 * Represents the count of friend requests grouped by {@link FriendRequestStatus} (R4).
 *
 * @param status the {@link FriendRequestStatus} category
 * @param count  the total number of requests with this status
 */
public record RequestStatusStat(
        FriendRequestStatus status,
        long count
) {}