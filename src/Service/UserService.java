package Service;
import domain.Friendship;
import domain.User;
import domain.Exceptions.ServiceException;
import Repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import util.paging.PagingRepository;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;


import java.util.ArrayList;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class UserService implements Observable<EntityChangeEvent> {    private final Repository<Long, User> userRepository;
    private final Repository<Long, Friendship> friendshipRepository;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    public UserService(Repository<Long, User> userRepository, Repository<Long, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }

    public User addUser(String firstName, String lastName, String email, String password) {
        User user = new User(firstName, lastName, email, password);
        userRepository.save(user);
        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.USER));
        return user;
    }

    public User deleteUser(long id) {
        User deletedUser = Optional.ofNullable(userRepository.delete(id))
                .orElseThrow(() -> new ServiceException("User with ID " + id + " not found"));

        StreamSupport.stream(friendshipRepository.findAll().spliterator(), false)
                .filter(f -> f.getFirstFriend().getID().equals(id) || f.getSecondFriend().getID().equals(id))
                .map(Friendship::getID)
                .collect(Collectors.toList())
                .forEach(friendshipRepository::delete);

        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.USER));
        return deletedUser;
    }

    public Iterable<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> findUser(Long id) {
        return userRepository.find(id);
    }

    /**
     * Retrieves a paginated list of users.
     *
     * @param pageable pagination parameters containing page number and page size
     * @return a {@link Page} of {@link User} entities
     * @throws IllegalArgumentException if {@code pageable} is {@code null}
     * @throws ServiceException         if the configured repository does not support pagination
     */
    public Page<User> getUsersOnPage(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null!");
        }
        //verifica la rulare daca implementeaza PagingRepository
        //merge doar pentru bd
        if (userRepository instanceof PagingRepository<Long, User> pagingRepo) {
            return pagingRepo.findAllOnPage(pageable);
        }
        throw new ServiceException("Pagination is only supported when repository.type=DATABASE!");
    }

    public User updateUser(Long id, String firstName, String lastName, String email, String password) {
        userRepository.find(id)
                .orElseThrow(() -> new ServiceException("User with ID " + id + " not found!"));
        User updatedUser = new User(firstName, lastName, email, password);
        updatedUser.setID(id);
        userRepository.update(updatedUser);
        notifyObservers(new EntityChangeEvent(EntityChangeEvent.Type.USER));
        return updatedUser;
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
