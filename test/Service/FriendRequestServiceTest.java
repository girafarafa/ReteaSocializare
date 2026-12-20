package Service;

import Repository.Repository;
import domain.Exceptions.ServiceException;
import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link FriendRequestService} using JUnit 5 and Mockito without a live database.
 */
@ExtendWith(MockitoExtension.class)
public class FriendRequestServiceTest {

    @Mock
    private Repository<Long, User> userRepository;

    @Mock
    private Repository<Long, FriendRequest> friendRequestRepository;

    @Mock
    private FriendshipService friendshipService;

    private FriendRequestService friendRequestService;

    private User alice;
    private User bob;

    @BeforeEach
    public void setUp() {
        friendRequestService = new FriendRequestService(userRepository, friendRequestRepository, friendshipService);

        alice = new User("Alice", "Pop", "alice@test.com", "pass123");
        alice.setID(1L);

        bob = new User("Bob", "Ionescu", "bob@test.com", "pass123");
        bob.setID(2L);
    }

    /**
     * Verifies that sending a friend request to oneself throws a {@link ServiceException}
     * and never persists anything to the repository.
     */
    @Test
    public void sendRequest_toSelf_throwsException() {
        assertThrows(ServiceException.class, () -> friendRequestService.sendRequest(1L, 1L));
        verify(friendRequestRepository, never()).save(any());
    }

    /**
     * Verifies that sending a duplicate PENDING request between two users
     * throws a {@link ServiceException} and does not save a duplicate request.
     */
    @Test
    public void sendRequest_duplicatePending_throwsException() {
        doReturn(Optional.of(alice)).when(userRepository).find(1L);
        doReturn(Optional.of(bob)).when(userRepository).find(2L);
        doReturn(List.of()).when(friendshipService).getFriendsOfUser(1L);

        FriendRequest existingPending = new FriendRequest(alice, bob, FriendRequestStatus.PENDING, LocalDateTime.now());
        existingPending.setID(10L);
        doReturn(List.of(existingPending)).when(friendRequestRepository).findAll();

        assertThrows(ServiceException.class, () -> friendRequestService.sendRequest(1L, 2L));
        verify(friendRequestRepository, never()).save(any());
    }

    /**
     * Verifies that approving a pending friend request updates its status to APPROVED
     * and creates a new friendship between the two users.
     */
    @Test
    public void respondToRequest_approve_updatesStatusAndSavesFriendship() {
        FriendRequest pendingRequest = new FriendRequest(alice, bob, FriendRequestStatus.PENDING, LocalDateTime.now());
        pendingRequest.setID(10L);

        doReturn(Optional.of(pendingRequest)).when(friendRequestRepository).find(10L);
        doReturn(null).when(friendRequestRepository).update(any(FriendRequest.class));

        friendRequestService.respondToRequest(10L, 2L, FriendRequestStatus.APPROVED);

        assertEquals(FriendRequestStatus.APPROVED, pendingRequest.getStatus());
        verify(friendRequestRepository).update(pendingRequest);
        verify(friendshipService).addFriendship(1L, 2L);
    }

    /**
     * Verifies that rejecting a pending friend request updates its status to REJECTED
     * and does NOT create a friendship.
     */
    @Test
    public void respondToRequest_reject_updatesStatusAndDoesNotSaveFriendship() {
        FriendRequest pendingRequest = new FriendRequest(alice, bob, FriendRequestStatus.PENDING, LocalDateTime.now());
        pendingRequest.setID(10L);

        doReturn(Optional.of(pendingRequest)).when(friendRequestRepository).find(10L);
        doReturn(null).when(friendRequestRepository).update(any(FriendRequest.class));

        friendRequestService.respondToRequest(10L, 2L, FriendRequestStatus.REJECTED);

        assertEquals(FriendRequestStatus.REJECTED, pendingRequest.getStatus());
        verify(friendRequestRepository).update(pendingRequest);
        verify(friendshipService, never()).addFriendship(any(), any());
    }
}