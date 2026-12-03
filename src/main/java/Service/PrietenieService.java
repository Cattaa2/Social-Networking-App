package Service;

import Repository.Repository;
import Repository.PrietenieDbRepository;
import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import exceptions.ServiceException;
import util.events.ChangeEventType;
import util.events.EntityChangeEvent;
import util.observer.Observable;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class PrietenieService implements Observable<EntityChangeEvent<Prietenie>> {
    private Repository<Integer, Utilizator> repoUtilizatori;
    private Repository<Tuple<Integer,Integer>, Prietenie> repoPrietenii;
    private final List<Observer<EntityChangeEvent<Prietenie>>> observers = new ArrayList<>();

    public PrietenieService(Repository<Tuple<Integer,Integer>, Prietenie> repoPrietenii, Repository<Integer, Utilizator> repoUtilizatori) {
        this.repoUtilizatori = repoUtilizatori;
        this.repoPrietenii = repoPrietenii;
        sincronizeazaPrietenii();
    }

    //adauga prietenii fiecarui utilizator in lista lui de prieteni
    private void sincronizeazaPrietenii() {
        List<Tuple<Integer,Integer>> prieteniiInvalide = StreamSupport.stream(repoPrietenii.findAll().spliterator(),false)
                .filter(p -> {
                    Optional<Utilizator> optU1 = repoUtilizatori.findOne(p.getIdUser1());
                    Optional<Utilizator> optU2 = repoUtilizatori.findOne(p.getIdUser2());

                    if(optU1.isPresent() && optU2.isPresent()){
                        optU1.get().addPrieten(optU2.get());
                        optU2.get().addPrieten(optU1.get());
                        return false;
                    } else{
                        System.err.println("Prietenie ingorata (lipeste un utilizator): " + p.getId());
                        return true;
                    }
                }).map(Prietenie::getId).collect(Collectors.toList());
        prieteniiInvalide.forEach(repoPrietenii::delete);
    }

    public void addPrietenie(int idUser1, int idUser2){
        Utilizator u1 = repoUtilizatori.findOne(idUser1).orElseThrow(() -> new ServiceException("Utilizatorul 1 nu exista!"));
        Utilizator u2 = repoUtilizatori.findOne(idUser2).orElseThrow(() -> new ServiceException("Utilizatorul 2 nu exista!"));

        Prietenie p = new Prietenie(idUser1,idUser2, LocalDateTime.now());
        if(repoPrietenii.save(p) != null){
            throw new ServiceException("Prietenia exista deja intre acesti utilizatori!");
        }
        u1.addPrieten(u2);
        u2.addPrieten(u1);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, p));
    }

    public void removePrietenie(int idUser1, int idUser2){
        Tuple<Integer,Integer> id = new Tuple<>(Math.min(idUser1,idUser2),Math.max(idUser1,idUser2));
        Prietenie stearsa = repoPrietenii.delete(id).orElseThrow(() -> new ServiceException("Prietenia nu exista!"));
        repoUtilizatori.findOne(idUser1).ifPresent(u1 -> repoUtilizatori.findOne(idUser2).ifPresent(u1::removePrieten));
        repoUtilizatori.findOne(idUser2).ifPresent(u2 -> repoUtilizatori.findOne(idUser1).ifPresent(u2::removePrieten));
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.DELETE, stearsa));
    }

    public Iterable<Prietenie> getAllPrietenii() {
        return repoPrietenii.findAll();
    }

    /**
     * Retrieves a page of friends for a user
     *
     * @param userId the id of the user
     * @param pageable the page parameters
     * @return a Page of friends
     * @throws ServiceException if the user doesn't exist
     * @throws UnsupportedOperationException if the repository is not database
     */
    public Page<Utilizator> getFriendsOnPage(int userId, Pageable pageable){
        repoUtilizatori.findOne(userId)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu id " + userId + " nu exista!"));
        if(repoPrietenii instanceof PrietenieDbRepository dbRepo){
            return dbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new UnsupportedOperationException("Paginarea functioneaza doar pt database");
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<Prietenie>> e) {
        observers.add(e);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<Prietenie>> e) {
        observers.remove(e);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<Prietenie> t) {
        observers.forEach(x -> x.update(t));
    }
}
