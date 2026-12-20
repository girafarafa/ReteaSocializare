package Service;

import domain.Exceptions.ServiceException;
import domain.FriendRequest;
import domain.Friendship;
import domain.User;
import domain.reports.ActivityEntry;
import domain.reports.FriendSuggestion;
import domain.reports.NetworkStats;
import domain.reports.UserStat;
import Repository.Repository;
import domain.FriendRequestStatus;
import domain.reports.MonthlyFriendshipStat;
import domain.reports.RequestStatusStat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import java.util.Comparator;
import java.util.Objects;
import java.time.YearMonth;
import java.util.Arrays;

public class ReportService {
    private final Repository<Long, User> userRepository;
    private final Repository<Long, Friendship> friendshipRepository;
    private final Repository<Long, FriendRequest> friendRequestRepository;

    public ReportService(Repository<Long,User> userRepository,
                         Repository<Long, Friendship> friendshipRepository,
                         Repository<Long, FriendRequest> friendRequestRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.friendRequestRepository = friendRequestRepository;
    }

    /**
     * Loads all friendships once and builds an undirected adjacency map mapping each user ID
     * to the set of their direct friends' IDs using Java Streams ({@code groupingBy}).
     *
     * @return a {@link Map} from user ID to the {@link Set} of connected friend IDs
     */
    protected Map<Long, Set<Long>> buildAdjacencyMap() {
        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .flatMap(f -> Stream.of(
                        Map.entry(f.getFirstFriend().getID(), f.getSecondFriend().getID()),
                        Map.entry(f.getSecondFriend().getID(), f.getFirstFriend().getID())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    /**
     * Helper method returning all users indexed by their ID.
     *
     * @return a {@link Map} from user ID to {@link User}
     */
    protected Map<Long, User> loadUsersById() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .collect(Collectors.toMap(User::getID, u -> u));
    }

    //metode pentru cele 4 rapoarte:

    /**
     * Generates a chronological activity history (R1) for the given user within the specified
     * inclusive time range, combining newly formed friendships and sent/received friend requests.
     *
     * @param userId the ID of the user whose activity is queried
     * @param from   the inclusive start timestamp of the period
     * @param to     the inclusive end timestamp of the period
     * @return a chronologically sorted {@link List} of {@link ActivityEntry} items
     * @throws IllegalArgumentException if any argument is {@code null} or if {@code from} is after {@code to}
     */
    public List<ActivityEntry> getActivityHistory(Long userId, LocalDateTime from, LocalDateTime to) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null.");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("Start and end dates cannot be null.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        } //verificare de data

        //imi ia toate priteniile
        Stream<ActivityEntry> friendshipStream = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> Objects.equals(f.getFirstFriend().getID(), userId)
                        || Objects.equals(f.getSecondFriend().getID(), userId))
                .filter(f -> f.getFriendsFrom() != null
                        && !f.getFriendsFrom().isBefore(from)
                        && !f.getFriendsFrom().isAfter(to))
                .map(f -> {
                    User otherUser = Objects.equals(f.getFirstFriend().getID(), userId)
                            ? f.getSecondFriend()
                            : f.getFirstFriend(); //conditie logica care sa imi afle prietenul nu userul
                    return new ActivityEntry(f.getFriendsFrom(), "FRIENDSHIP", otherUser, "ACTIVE");
                });

        Stream<ActivityEntry> requestStream = StreamSupport.stream(friendRequestRepository.findAll().spliterator(), false)
                .filter(r -> Objects.equals(r.getFrom().getID(), userId)
                        || Objects.equals(r.getTo().getID(), userId)) //doar cererile unde apare si el
                .filter(r -> r.getDate() != null
                        && !r.getDate().isBefore(from)
                        && !r.getDate().isAfter(to))
                .map(r -> {
                    boolean isSender = Objects.equals(r.getFrom().getID(), userId);
                    User otherUser = isSender ? r.getTo() : r.getFrom(); //true daca el a trimis
                    String type = isSender ? "SENT_REQUEST" : "RECEIVED_REQUEST";
                    return new ActivityEntry(r.getDate(), type, otherUser, r.getStatus().name());
                });

        return Stream.concat(friendshipStream, requestStream)
                .sorted(Comparator.comparing(ActivityEntry::date))
                .toList();
    }

    /**
     * Returns the top {@code N} users ranked by their number of friends in descending order (R2).
     * Ties are broken alphabetically by last name and then first name.
     *
     * @param topN the maximum number of top users to return (must be greater than 0)
     * @return a sorted {@link List} of up to {@code topN} {@link UserStat} records
     * @throws IllegalArgumentException if {@code topN} is less than or equal to 0
     */
    public List<UserStat> getTopUsersByFriends(int topN) {
        if (topN <= 0) {
            throw new IllegalArgumentException("Top N must be greater than 0.");
        }
        Map<Long, Set<Long>> adjacencyMap = buildAdjacencyMap();

        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .map(user -> new UserStat(
                        user,
                        adjacencyMap.getOrDefault(user.getID(), Set.of()).size() //numararea prieteniilor
                ))
                .sorted(Comparator
                        .comparingLong(UserStat::friendCount).reversed()
                        .thenComparing(stat -> stat.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(stat -> stat.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .limit(topN)
                .toList();
    }

    /**
     * Recommends friends-of-friends (R3) for the specified user who are not already direct
     * friends and are not the user themselves, ranked in descending order by mutual friend count.
     *
     * @param userId the ID of the user receiving friend suggestions
     * @return a sorted {@link List} of {@link FriendSuggestion} records with mutual friend counts
     * @throws IllegalArgumentException if {@code userId} is {@code null}
     */
    public List<FriendSuggestion> getFriendSuggestions(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null.");
        }

        Map<Long, Set<Long>> adjacencyMap = buildAdjacencyMap();
        Map<Long, User> usersById = loadUsersById();
        Set<Long> directFriends = adjacencyMap.getOrDefault(userId, Set.of());

        Map<Long, Long> mutualCounts = directFriends.stream()
                .flatMap(friendId -> adjacencyMap.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId) && !directFriends.contains(candidateId))//verifica sa nu fie prieten cu el
                .collect(Collectors.groupingBy(candidateId -> candidateId, Collectors.counting()));//grupeaza si numara

        return mutualCounts.entrySet().stream()
                .filter(entry -> usersById.containsKey(entry.getKey()))
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator
                        .comparingLong(FriendSuggestion::mutualFriendsCount).reversed()
                        .thenComparing(s -> s.suggestedUser().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.suggestedUser().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Computes user-scoped statistics (R4): the count of friend requests involving the user
     * grouped by {@link FriendRequestStatus} and the count of the user's newly created friendships
     * grouped by calendar month.
     *
     * @param userId the ID of the target user
     * @return a {@link NetworkStats} record containing both statistical breakdowns
     * @throws IllegalArgumentException if {@code userId} is {@code null}
     * @throws ServiceException         if no user with {@code userId} exists
     */
    public NetworkStats getNetworkStatistics(Long userId) {
        //validarea utilizatorului
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null!");
        }
        userRepository.find(userId)
                .orElseThrow(() -> new ServiceException("User with ID " + userId + " not found!"));

        Map<FriendRequestStatus, Long> countsByStatus = StreamSupport.stream(
                        friendRequestRepository.findAll().spliterator(), false)//ia toate cererile
                .filter(r -> r.getStatus() != null)
                .filter(r -> r.getFrom() != null && r.getTo() != null) // verifica de user
                .filter(r -> Objects.equals(r.getFrom().getID(), userId)
                        || Objects.equals(r.getTo().getID(), userId))
                .collect(Collectors.groupingBy(FriendRequest::getStatus, Collectors.counting()));//grupare dupa status

        List<RequestStatusStat> requestStats = Arrays.stream(FriendRequestStatus.values())
                .map(status -> new RequestStatusStat(status, countsByStatus.getOrDefault(status, 0L)))
                .toList(); //pun val de 0

        Map<YearMonth, Long> countsByMonth = StreamSupport.stream(
                        friendshipRepository.findAll().spliterator(), false)
                .filter(f -> f.getFriendsFrom() != null)
                .filter(f -> f.getFirstFriend() != null && f.getSecondFriend() != null)
                .filter(f -> Objects.equals(f.getFirstFriend().getID(), userId)
                        || Objects.equals(f.getSecondFriend().getID(), userId))
                .collect(Collectors.groupingBy(
                        f -> YearMonth.from(f.getFriendsFrom()), //pastreaza doar luna si anul
                        Collectors.counting()));

        List<MonthlyFriendshipStat> monthlyStats = countsByMonth.entrySet().stream()
                .map(entry -> new MonthlyFriendshipStat(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(MonthlyFriendshipStat::month))
                .toList();//le transform in record si sorted cronologic

        return new NetworkStats(requestStats, monthlyStats);
    }

}
