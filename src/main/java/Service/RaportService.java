package Service;

import Repository.Repository;
import domain.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class RaportService {
    private final Repository<Integer, Utilizator> utilizatorRepo;
    private final Repository<Tuple<Integer, Integer>, Prietenie> prietenieRepo;
    private final Repository<Long, CererePrietenie> cerereRepo;

    public record IstoricItem(LocalDateTime data, String tip, String partener, String status) {}
    public record UserStat(Utilizator user, long nrPrieteni) {}
    public record FriendSuggestion(Utilizator user, long prieteniComuni) {}
    public record StatusStat(RequestStatus status, long count) {}
    public record MonthStat(YearMonth luna, long count) {}
    public record UserStatistics(List<StatusStat> cereriPeStatus, List<MonthStat> prieteniiPeLuni) {}

    public RaportService(Repository<Integer, Utilizator> utilizatorRepo,
                         Repository<Tuple<Integer, Integer>, Prietenie> prietenieRepo,
                         Repository<Long, CererePrietenie> cerereRepo) {
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieRepo = prietenieRepo;
        this.cerereRepo = cerereRepo;
    }

    /**
     * Loads all users into a lookup map indexed by user ID.
     *
     * @return map of user ID to {@link Utilizator}
     */
    private Map<Integer, Utilizator> loadUsersMap() {
        return StreamSupport.stream(utilizatorRepo.findAll().spliterator(), false)
                .collect(Collectors.toMap(Utilizator::getId, Function.identity()));
    }

    /**
     * Formats a user's full name by their ID.
     *
     * @param usersById lookup map of users
     * @param userId    target user ID
     * @return formatted full name ("Nume Prenume") or fallback ID string
     */
    private String resolveUserName(Map<Integer, Utilizator> usersById, Integer userId) {
        Utilizator u = usersById.get(userId);
        return u != null ? u.getNume() + " " + u.getPrenume() : "User #" + userId;
    }

    /**
     * R1: Generates the chronological activity history (created friendships and sent/received
     * friend requests) for the given user within the inclusive date interval.
     *
     * @param currentUserId the ID of the current user
     * @param from          the start date (inclusive)
     * @param to            the end date (inclusive)
     * @return chronologically sorted list of {@link IstoricItem} records
     */
    public List<IstoricItem> getIstoricPerioada(Integer currentUserId, LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(LocalTime.MAX);
        Map<Integer, Utilizator> usersById = loadUsersMap();

        Stream<IstoricItem> prieteniiStream = StreamSupport.stream(prietenieRepo.findAll().spliterator(), false)
                .filter(p -> p.getIdUser1() == currentUserId || p.getIdUser2() == currentUserId)
                .filter(p -> !p.getData().isBefore(start) && !p.getData().isAfter(end))
                .map(p -> {
                    Integer partnerId = (p.getIdUser1() == currentUserId) ? p.getIdUser2() : p.getIdUser1();
                    return new IstoricItem(p.getData(),
                            "Prietenie creata",
                            resolveUserName(usersById, partnerId),
                            "ACTIVA"
                    );
                });

        Stream<IstoricItem> cereriStream = StreamSupport.stream(cerereRepo.findAll().spliterator(), false)
                .filter(c -> c.getFrom().equals(currentUserId) || c.getTo().equals(currentUserId))
                .filter(c -> !c.getDate().isBefore(start) && !c.getDate().isAfter(end))
                .map(c -> {
                    boolean isSent = c.getFrom().equals(currentUserId);
                    Integer partnerId = isSent ? c.getTo() : c.getFrom();
                    String tip = isSent ? "Cerere trimisa" : "Cerere primita";
                    return new IstoricItem(
                            c.getDate(),
                            tip,
                            resolveUserName(usersById, partnerId),
                            c.getStatus().name()
                    );
                });

        return Stream.concat(prieteniiStream, cereriStream)
                .sorted(Comparator.comparing(IstoricItem::data))
                .collect(Collectors.toList());
    }

    /**
     * Builds an undirected adjacency map (userId -> set of friend IDs) by loading
     * friendships once and grouping them via streams.
     *
     * @return map associating each user ID with their set of friend IDs
     */
    private Map<Integer, Set<Integer>> buildAdjacencyMap() {
        return StreamSupport.stream(prietenieRepo.findAll().spliterator(), false)
                .flatMap(p -> Stream.of(
                        Map.entry(p.getIdUser1(), p.getIdUser2()),
                        Map.entry(p.getIdUser2(), p.getIdUser1())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    /**
     * R2: Computes the top N users ordered descending by friend count,
     * and ascending by last name (and first name) in case of ties.
     *
     * @param n maximum number of users to return
     * @return ordered list of {@link UserStat} records
     */
    public List<UserStat> getTopNUsers(int n) {
        if (n <= 0) {
            return List.of();
        }
        Map<Integer, Set<Integer>> adj = buildAdjacencyMap();

        return StreamSupport.stream(utilizatorRepo.findAll().spliterator(), false)
                .map(u -> new UserStat(u, adj.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                        .thenComparing(s -> s.user().getNume(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getPrenume(), String.CASE_INSENSITIVE_ORDER))
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3: Computes friend suggestions (friends of friends who are not already friends
     * with the current user), sorted descending by the number of mutual friends.
     *
     * @param currentUserId the ID of the current user
     * @return sorted list of {@link FriendSuggestion} records
     */
    public List<FriendSuggestion> getFriendSuggestions(Integer currentUserId) {
        Map<Integer, Set<Integer>> adj = buildAdjacencyMap();
        Set<Integer> directFriends = adj.getOrDefault(currentUserId, Set.of());
        Map<Integer, Utilizator> usersById = loadUsersMap();

        return directFriends.stream()
                .flatMap(friendId -> adj.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(currentUserId) && !directFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> usersById.containsKey(entry.getKey()))
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::prieteniComuni).reversed()
                        .thenComparing(s -> s.user().getNume(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getPrenume(), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * R4: Computes statistics for the current user: friend request counts per status
     * and new friendships created per month.
     *
     * @param currentUserId the ID of the current user
     * @return aggregated {@link UserStatistics} record
     */
    public UserStatistics getUserStatistics(Integer currentUserId) {
        Map<RequestStatus, Long> statusCounts = StreamSupport.stream(cerereRepo.findAll().spliterator(), false)
                .filter(c -> c.getFrom().equals(currentUserId) || c.getTo().equals(currentUserId))
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, Collectors.counting()));

        List<StatusStat> cereriPeStatus = Arrays.stream(RequestStatus.values())
                .map(status -> new StatusStat(status, statusCounts.getOrDefault(status, 0L)))
                .collect(Collectors.toList());

        List<MonthStat> prieteniiPeLuni = StreamSupport.stream(prietenieRepo.findAll().spliterator(), false)
                .filter(p -> p.getIdUser1() == currentUserId || p.getIdUser2() == currentUserId)
                .collect(Collectors.groupingBy(p -> YearMonth.from(p.getData()), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new MonthStat(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());

        return new UserStatistics(cereriPeStatus, prieteniiPeLuni);
    }
}
