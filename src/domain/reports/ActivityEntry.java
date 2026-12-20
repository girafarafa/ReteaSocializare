package domain.reports;

import domain.User;
import java.time.LocalDateTime;

/**
 * Represents a chronological activity entry (a newly formed friendship or a sent/received friend request)
 * within a requested time interval for report R1.
 *
 * @param date        the timestamp when the friendship was created or the request was sent
 * @param type        the activity category (e.g., "FRIENDSHIP", "SENT_REQUEST", "RECEIVED_REQUEST")
 * @param relatedUser the other {@link User} involved in the friendship or request
 * @param status      the request status (e.g., "PENDING", "APPROVED", "REJECTED") or "ACTIVE" for friendships
 */
public record ActivityEntry(
        LocalDateTime date,
        String type,
        User relatedUser,
        String status
) {}