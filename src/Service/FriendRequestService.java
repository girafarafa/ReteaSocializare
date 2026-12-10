package Service;

import Repository.Repository;
import domain.Exceptions.ServiceException;
import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;

public class FriendRequestService implements Observable<EntityChangeEvent> {
    private final Repository<Long, User> userRepository;
    private final Repository<Long, FriendRequest> friendRequestRepository;
    private final FriendshipService friendshipService;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    public FriendRequestService(Repository<Long, User> userRepository,
                                Repository<Long, FriendRequest> friendRequestRepository,
                                FriendshipService friendshipService) {
        this.userRepository = userRepository;
        this.friendRequestRepository = friendRequestRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a new friend request from one user to another.
     *
     * @param fromUserId the ID of the sender user
     * @param toUserId   the ID of the receiver user
     * @return the created {@link FriendRequest}
     * @throws IllegalArgumentException if either ID is {@code null}
     * @throws ServiceException         if users do not exist, are the same user, are already friends,
     *                                  or already have a pending request in either direction
     */
    public FriendRequest sendRequest(Long fromUserId, Long toUserId) {
        if (fromUserId == null || toUserId == null) {
            throw new IllegalArgumentException("User IDs cannot be null!");
        }
        if (fromUserId.equals(toUserId)) {
            throw new ServiceException("You cannot send a friend request to yourself!");
        }

        User fromUser = userRepository.find(fromUserId)
                .orElseThrow(() -> new ServiceException("Sender user with ID " + fromUserId + " not found!"));
        User toUser = userRepository.find(toUserId)
                .orElseThrow(() -> new ServiceException("Receiver user with ID " + toUserId + " not found!"));

        //verifica daca prietenia exista deja
        boolean alreadyFriends = friendshipService.getFriendsOfUser(fromUserId).stream()
                .anyMatch(friend -> friend.getID().equals(toUserId));
        if (alreadyFriends) {
            throw new ServiceException("Users are already friends!");
        }

        //verifica daca exista deja o cerere de prietenie din ambele directii
        boolean pendingExists = StreamSupport.stream(friendRequestRepository.findAll().spliterator(), false)//procesare iterativa
                .anyMatch(req -> req.getStatus() == FriendRequestStatus.PENDING &&
                        ((req.getFrom().getID().equals(fromUserId) && req.getTo().getID().equals(toUserId)) ||
                                (req.getFrom().getID().equals(toUserId) && req.getTo().getID().equals(fromUserId))));
        if (pendingExists) {
            throw new ServiceException("A pending friend request already exists between these two users!");
        }

        FriendRequest request = new FriendRequest(fromUser, toUser, FriendRequestStatus.PENDING, LocalDateTime.now());
        friendRequestRepository.save(request);
        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.FRIEND_REQUEST));
        return request;
    }

    /**
     * Responds to a pending friend request (approve or reject). Only the receiver can respond, and only once.
     *
     * @param requestId   the ID of the friend request
     * @param responderId the ID of the user responding to the request
     * @param newStatus   the decision ({@link FriendRequestStatus#APPROVED} or {@link FriendRequestStatus#REJECTED})
     * @throws IllegalArgumentException if any argument is {@code null} or {@code newStatus} is {@code PENDING}
     * @throws ServiceException         if the request does not exist, the responder is not the receiver,
     *                                  or the request was already answered
     */
    public void respondToRequest(Long requestId, Long responderId, FriendRequestStatus newStatus) {
        if (requestId == null || responderId == null || newStatus == null) {
            throw new IllegalArgumentException("Arguments cannot be null!");
        }
        if (newStatus == FriendRequestStatus.PENDING) {
            throw new IllegalArgumentException("Response status must be APPROVED or REJECTED!");
        }

        FriendRequest request = friendRequestRepository.find(requestId)
                .orElseThrow(() -> new ServiceException("Friend request with ID " + requestId + " not found!"));

        if (!request.getTo().getID().equals(responderId)) {
            throw new ServiceException("Only the recipient of the friend request can respond to it!");
        }

        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ServiceException("This friend request has already been answered (" + request.getStatus() + ")!");
        }

        request.setStatus(newStatus);
        request.setDate(LocalDateTime.now());
        friendRequestRepository.update(request);

        if (newStatus == FriendRequestStatus.APPROVED) {
            friendshipService.addFriendship(request.getFrom().getID(), request.getTo().getID());
        }

        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.FRIEND_REQUEST));
    }

    /**
     * Retrieves all friend requests received by a specific user.
     *
     * @param userId the ID of the recipient user
     * @return a list of {@link FriendRequest} entities sent to {@code userId}
     */
    public List<FriendRequest> getReceivedRequests(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null!");
        }
        return StreamSupport.stream(friendRequestRepository.findAll().spliterator(), false)
                .filter(req -> req.getTo().getID().equals(userId))
                .toList();
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent> e) {
        observers.add(e);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent> e) {
        observers.remove(e);
    }

    @Override
    public void notifyObservers(EntityChangeEvent t) {
        observers.forEach(o -> o.update(t));
    }
}