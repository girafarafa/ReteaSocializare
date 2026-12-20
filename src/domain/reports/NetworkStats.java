package domain.reports;

import java.util.List;

/**
 * Aggregates the statistical breakdowns for report R4: request counts by status
 * and new friendship counts by month.
 *
 * @param requestsByStatus   list of {@link RequestStatusStat} entries
 * @param friendshipsByMonth list of {@link MonthlyFriendshipStat} entries sorted chronologically
 */
public record NetworkStats(
        List<RequestStatusStat> requestsByStatus,
        List<MonthlyFriendshipStat> friendshipsByMonth
) {}