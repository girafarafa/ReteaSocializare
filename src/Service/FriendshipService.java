package Service;

import Repository.Repository;
import domain.Exceptions.ServiceException;
import domain.Friendship;
import domain.User;
import Repository.FriendshipDbRepository;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.time.LocalDateTime;
import java.util.*;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class FriendshipService implements Observable<EntityChangeEvent> {
    private final Repository<Long, User> userRepository;
    private final Repository<Long, Friendship> friendshipRepository;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    public FriendshipService(Repository<Long, User> userRepository, Repository<Long, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }

    public Friendship addFriendship(Long idUser1, Long idUser2) {
        User user1 = userRepository.find(idUser1)
                .orElseThrow(() -> new ServiceException("User with ID " + idUser1 + " not found"));

        User user2 = userRepository.find(idUser2)
                .orElseThrow(() -> new ServiceException("User with ID " + idUser2 + " not found"));

        Friendship newfriendship=new Friendship(user1,user2, LocalDateTime.now());

        //verific daca prietenia exista deja
        boolean exists=StreamSupport.stream(friendshipRepository.findAll().spliterator(),false)
                        .anyMatch(newfriendship::equals);

        if (exists) {
            throw new ServiceException("Friendship already exists");
        }
        friendshipRepository.save(newfriendship);
        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.FRIENDSHIP));
        return newfriendship;
    }

    public void removeFriendship(Long idUser1, Long idUser2) {
        Long friendshipID = StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> (f.getFirstFriend().getID().equals(idUser1) && f.getSecondFriend().getID().equals(idUser2)) ||
                        (f.getFirstFriend().getID().equals(idUser2) && f.getSecondFriend().getID().equals(idUser1)))
                .map(Friendship::getID)
                .findFirst()
                .orElseThrow(() -> new ServiceException("Friendship between users " + idUser1 + " and " + idUser2 + " not found"));

        friendshipRepository.delete(friendshipID);
        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.FRIENDSHIP));
    }

    public List<User> getFriendsOfUser(Long userId) {
        User user = userRepository.find(userId)
                .orElseThrow(() -> new ServiceException("User with ID " + userId + " not found"));

        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> f.getFirstFriend().getID().equals(userId) || f.getSecondFriend().getID().equals(userId))
                .map(f -> f.getFirstFriend().getID().equals(userId) ? f.getSecondFriend() : f.getFirstFriend())
                .distinct()
                .sorted(Comparator.comparing(User::getLastName).thenComparing(User::getFirstName))
                .collect(Collectors.toList());
    }

    public Iterable<Friendship> getAllFriendships() {
        return friendshipRepository.findAll();
    }

    /**
     * Retrieves a paginated list of friends for a specific user.
     *
     * @param userId   the ID of the user whose friends are queried
     * @param pageable pagination parameters containing page number and page size
     * @return a {@link Page} of {@link User} entities representing the user's friends
     * @throws IllegalArgumentException if {@code userId} or {@code pageable} is {@code null}
     * @throws ServiceException         if the user does not exist or if pagination is not supported
     */
    public Page<User> getFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null!");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null!");
        }
        userRepository.find(userId)
                .orElseThrow(() -> new ServiceException("User with ID " + userId + " not found"));

        if (friendshipRepository instanceof FriendshipDbRepository dbRepo) {
            return dbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new ServiceException("Friend pagination is only supported when repository.type=DATABASE!");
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
