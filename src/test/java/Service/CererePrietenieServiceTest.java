package Service;

import Repository.Repository;
import domain.CererePrietenie;
import domain.RequestStatus;
import domain.Utilizator;
import exceptions.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CererePrietenieService} using Mockito mocks.
 */
@ExtendWith(MockitoExtension.class)
class CererePrietenieServiceTest {

    @Mock
    private Repository<Long, CererePrietenie> repoCereri;

    @Mock
    private Repository<Integer, Utilizator> repoUtilizatori;

    @Mock
    private PrietenieService prietenieService;

    private CererePrietenieService service;

    /**
     * Initializes the service under test with mocked dependencies before each test.
     */
    @BeforeEach
    void setUp() {
        service = new CererePrietenieService(repoCereri, repoUtilizatori, prietenieService);
    }

    /**
     * Verifies that sending a friend request to oneself throws an {@link IllegalArgumentException}
     * and does not save anything in the repository.
     */
    @Test
    void sendRequest_toSelf_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> service.sendRequest(1, 1));
        verify(repoCereri, never()).save(any());
    }

    /**
     * Verifies that sending a duplicate PENDING friend request between the same two users
     * throws a {@link ServiceException}.
     */
    @Test
    void sendRequest_duplicatePending_throwsException() {
        Utilizator u1 = new Utilizator(1, "Ana", "Pop");
        Utilizator u2 = new Utilizator(2, "Ion", "Ionescu");
        CererePrietenie existingPending = new CererePrietenie(10L, 1, 2, RequestStatus.PENDING, LocalDateTime.now());

        when(repoUtilizatori.findOne(1)).thenReturn(Optional.of(u1));
        when(repoUtilizatori.findOne(2)).thenReturn(Optional.of(u2));
        when(prietenieService.getAllPrietenii()).thenReturn(List.of());
        when(repoCereri.findAll()).thenReturn(List.of(existingPending));

        assertThrows(ServiceException.class, () -> service.sendRequest(1, 2));
        verify(repoCereri, never()).save(any());
    }

    /**
     * Verifies that approving a pending request sets its status to {@link RequestStatus#APPROVED}
     * and triggers saving the new friendship.
     */
    @Test
    void respondToRequest_approved_updatesStatusAndSavesFriendship() {
        CererePrietenie pending = new CererePrietenie(10L, 1, 2, RequestStatus.PENDING, LocalDateTime.now());
        when(repoCereri.findOne(10L)).thenReturn(Optional.of(pending));

        service.respondToRequest(10L, 2, RequestStatus.APPROVED);

        assertEquals(RequestStatus.APPROVED, pending.getStatus());
        verify(repoCereri).update(pending);
        verify(prietenieService).addPrietenie(1, 2);
    }

    /**
     * Verifies that rejecting a pending request sets its status to {@link RequestStatus#REJECTED}
     * and never saves a friendship.
     */
    @Test
    void respondToRequest_rejected_updatesStatusAndDoesNotSaveFriendship() {
        CererePrietenie pending = new CererePrietenie(10L, 1, 2, RequestStatus.PENDING, LocalDateTime.now());
        when(repoCereri.findOne(10L)).thenReturn(Optional.of(pending));

        service.respondToRequest(10L, 2, RequestStatus.REJECTED);

        assertEquals(RequestStatus.REJECTED, pending.getStatus());
        verify(repoCereri).update(pending);
        verify(prietenieService, never()).addPrietenie(anyInt(), anyInt());
    }

    /**
     * Verifies that a valid friend request between two non-friend users is saved with PENDING status.
     */
    @Test
    void sendRequest_validUsers_savesPendingRequest() {
        Utilizator u1 = new Utilizator(1, "Ana", "Pop");
        Utilizator u2 = new Utilizator(2, "Ion", "Ionescu");

        when(repoUtilizatori.findOne(1)).thenReturn(Optional.of(u1));
        when(repoUtilizatori.findOne(2)).thenReturn(Optional.of(u2));
        when(prietenieService.getAllPrietenii()).thenReturn(List.of());
        when(repoCereri.findAll()).thenReturn(List.of());

        CererePrietenie created = service.sendRequest(1, 2);

        assertNotNull(created);
        assertEquals(RequestStatus.PENDING, created.getStatus());
        verify(repoCereri).save(any(CererePrietenie.class));
    }
}