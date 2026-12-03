package Service;

import Repository.Repository;
import Repository.PagingRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class UtilizatorService implements Observable<EntityChangeEvent<Utilizator>> {
    private Repository<Integer, Utilizator> repoUtilizatori;
    private Repository<Tuple<Integer,Integer>, Prietenie> repoPrietenii;
    private final List<Observer<EntityChangeEvent<Utilizator>>> observers = new ArrayList<>();

    public UtilizatorService(Repository<Integer, Utilizator> repoUtilizatori,  Repository<Tuple<Integer,Integer>, Prietenie> repoPrietenii) {
        this.repoUtilizatori = repoUtilizatori;
        this.repoPrietenii = repoPrietenii;
    }

    public Utilizator addUtilizator(String nume, String prenume){
        Utilizator u = new Utilizator(prenume,nume);
        if(repoUtilizatori.save(u) != null){
            throw new ServiceException("Utilizatorul exista deja!");
        }
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, u));
        return u;
    }

    public void removeUtilizator(int id){
        Utilizator toDelete = repoUtilizatori.findOne(id).orElseThrow(() -> new ServiceException("Utilizatorul nu exista"));
        toDelete.getPrieteni().forEach(prieten -> prieten.removePrieten(toDelete));
        StreamSupport.stream(repoPrietenii.findAll().spliterator(), false)
                .filter(p -> p.getIdUser1() == id || p.getIdUser2() == id )
                .map(Prietenie::getId)
                .collect(Collectors.toList())
                .forEach(repoPrietenii::delete);
        repoUtilizatori.delete(id);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.DELETE, toDelete));
    }

    /**
     * Updates an existing user's last and first name and notifies observers.
     *
     * @param id      the ID of the user to update
     * @param nume    the new last name
     * @param prenume the new first name
     * @return the updated {@link Utilizator}
     */
    public Utilizator updateUtilizator(Integer id, String nume, String prenume) {
        Utilizator existent = repoUtilizatori.findOne(id)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID " + id + " nu exista!"));
        Utilizator nou = new Utilizator(nume, prenume);
        nou.setId(id);
        repoUtilizatori.update(nou);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.UPDATE, nou, existent));
        return nou;
    }

    public Iterable<Utilizator> getAllUtilizatori(){
        return repoUtilizatori.findAll();
    }

    /**
     * Retrieves a page of users. Works only with database repo
     *
     * @param pageable the pagination parameters
     * @return a Page of users
     * @throws UnsupportedOperationException if the repository is not database
     */
    public Page<Utilizator> getUtilizatoriOnPage(Pageable pageable){
        if(repoUtilizatori instanceof PagingRepository<Integer, Utilizator> pagingRepo){
            return pagingRepo.findAllOnPage(pageable);
        }
        throw new UnsupportedOperationException("Paginarea functioneaza doar pentru database");
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<Utilizator>> e) {
        observers.add(e);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<Utilizator>> e) {
        observers.remove(e);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<Utilizator> t) {
        observers.forEach(x -> x.update(t));
    }
}
