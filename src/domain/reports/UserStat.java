package domain.reports;

import domain.User;

/**
 * Holds a {@link User} and their total number of active friends for the Top N ranking report (R2).
 *
 * @param user        the {@link User} being ranked
 * @param friendCount the total number of friends of this user
 */
public record UserStat(
        User user,
        long friendCount
) {}