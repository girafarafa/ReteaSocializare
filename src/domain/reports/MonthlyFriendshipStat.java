package domain.reports;

import java.time.YearMonth;

/**
 * Represents the count of newly created friendships for a specific calendar month (R4).
 *
 * @param month the {@link YearMonth} (year and month)
 * @param count the number of friendships created in that month
 */
public record MonthlyFriendshipStat(
        YearMonth month,
        long count
) {}