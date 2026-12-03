package Service;

import Repository.Repository;
import domain.CererePrietenie;
import domain.Prietenie;
import domain.RequestStatus;
import domain.Utilizator;
import exceptions.ServiceException;
import util.events.ChangeEventType;
import util.events.EntityChangeEvent;
import util.observer.Observable;
import util.observer.Observer;

import java.util.ArrayList;
import java.util.List;

public class CererePrietenieService implements Observable<EntityChangeEvent<CererePrietenie>> {
    private final Repository<Long, CererePrietenie> repoCereri;
    private final Repository<Integer, Utilizator> repoUtilizatori;
    private final PrietenieService prietenieService;
    private final List<Observer<EntityChangeEvent<CererePrietenie>>> observers = new ArrayList<>();

    /**
     * Constructs a new CererePrietenieService.
     *
     * @param repoCereri       the repository for friend requests
     * @param repoUtilizatori  the repository for users
     * @param prietenieService the friendship service used to save approved friendships
     */
    public CererePrietenieService(Repository<Long, CererePrietenie> repoCereri,
                                  Repository<Integer,Utilizator> repoUtilizatori,
                                  PrietenieService prietenieService) {
        this.repoCereri = repoCereri;
        this.repoUtilizatori = repoUtilizatori;
        this.prietenieService = prietenieService;
    }

    /**
     * Sends a new friend request from one user to another after validating all business rules.
     *
     * @param fromId the ID of the sender
     * @param toId   the ID of the receiver
     * @return the saved {@link CererePrietenie}
     * @throws IllegalArgumentException if {@code fromId} equals {@code toId}
     * @throws ServiceException      if users do not exist, are already friends, or a pending request exists
     */
    public CererePrietenie sendRequest(Integer fromId, Integer toId){
        if(fromId == null || toId == null){
            throw new IllegalArgumentException("ID-urile utilizatorilor nu pot fi null!");
        }
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Nu poti trimite o cerere de prietenie catre tine insuti!");
        }
        repoUtilizatori.findOne(fromId)
                .orElseThrow(() -> new ServiceException("Utilizatorul (ID " + fromId + ") nu exista!"));
        repoUtilizatori.findOne(toId)
                .orElseThrow(() -> new ServiceException("Utilizatorul (ID " + toId + ") nu exista!"));

        for(Prietenie p : prietenieService.getAllPrietenii()){
            Integer id1 = p.getIdUser1();
            Integer id2 = p.getIdUser2();
            if(id1.equals(fromId) && id2.equals(toId) || id1.equals(toId) && id2.equals(fromId)){
                throw new ServiceException("Utilizatorii sunt deja prieteni!");
            }
        }
        for (CererePrietenie req : repoCereri.findAll()) {
            boolean samePair = (req.getFrom().equals(fromId) && req.getTo().equals(toId))
                    || (req.getFrom().equals(toId) && req.getTo().equals(fromId));
            if (samePair && req.getStatus() == RequestStatus.PENDING) {
                throw new ServiceException("Exista deja o cerere de prietenie PENDING intre acesti utilizatori!");
            }
        }

        CererePrietenie cerere = new CererePrietenie(fromId, toId);
        repoCereri.save(cerere);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, cerere));
        return cerere;
    }

    /**
     * Responds to a pending friend request (approve or reject).
     *
     * @param requestId    the ID of the friend request
     * @param responderId  the ID of the user attempting to respond (must be the receiver)
     * @param newStatus    either {@link RequestStatus#APPROVED} or {@link RequestStatus#REJECTED}
     * @throws IllegalArgumentException if the responder is not the recipient or status is invalid
     * @throws ServiceException      if the request does not exist or is no longer pending
     */
    public void respondToRequest(Long requestId, Integer responderId, RequestStatus newStatus){
        if(newStatus != RequestStatus.APPROVED && newStatus != RequestStatus.REJECTED){
            throw new IllegalArgumentException("Raspunsul trebuie sa fie APPROVED sau REJECTED!");
        }
        CererePrietenie cerere = repoCereri.findOne(requestId)
                .orElseThrow(() -> new ServiceException("Cererea de prietenie nu exista!"));
        if(!cerere.getTo().equals(responderId)){
            throw new IllegalArgumentException("Doar destinatarul poate raspunde la aceasta cerere!");
        }
        if (cerere.getStatus() != RequestStatus.PENDING) {
            throw new ServiceException("S-a raspuns deja la aceasta cerere (status curent: " + cerere.getStatus() + ")!");
        }
        cerere.setStatus(newStatus);
        repoCereri.update(cerere);
        if(newStatus == RequestStatus.APPROVED){
            prietenieService.addPrietenie(cerere.getFrom(), cerere.getTo());
        }
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.UPDATE, cerere));
    }

    /**
     * Returns all friend requests received by a specific user.
     *
     * @param userId the ID of the receiver
     * @return a list of received {@link CererePrietenie} objects
     */
    public List<CererePrietenie> getReceivedRequests(Integer userId){
        List<CererePrietenie> requests = new ArrayList<>();
        for(CererePrietenie req : repoCereri.findAll()){
            if(req.getTo().equals(userId)){
                requests.add(req);
            }
        }
        return requests;
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<CererePrietenie>> e) {
        observers.add(e);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<CererePrietenie>> e) {
        observers.remove(e);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<CererePrietenie> t) {
        observers.forEach(x -> x.update(t));
    }
}
