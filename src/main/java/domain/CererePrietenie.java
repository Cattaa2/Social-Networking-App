package domain;

import java.time.LocalDateTime;
import java.util.Objects;

public class CererePrietenie extends Entity<Long> {
    private Integer from;
    private Integer to;
    private RequestStatus status;
    private LocalDateTime date;

    /**
     * Creates a friend request with all fields specified (used when loading from the database).
     *
     * @param id     the id of the request
     * @param from   the ID of the user who sent the request
     * @param to     the ID of the user who received the request
     * @param status the current status of the request
     * @param date   the date and time when the request was created
     */
    public CererePrietenie(Long id, Integer from, Integer to, RequestStatus status, LocalDateTime date) {
        setId(id);
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Creates a new pending friend request with the current timestamp.
     *
     * @param from the ID of the sender
     * @param to   the ID of the receiver
     */
    public CererePrietenie(Integer from, Integer to) {
        this(null, from, to, RequestStatus.PENDING, LocalDateTime.now());
    }

    public Integer getFrom() {
        return from;
    }

    public Integer getTo() {
        return to;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setFrom(Integer from) {
        this.from = from;
    }

    public void setTo(Integer to) {
        this.to = to;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CererePrietenie that)) return false;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), from, to, status, date);
    }

    @Override
    public String toString() {
        return "CererePrietenie{" +
                "id=" + getId() +
                ", from=" + from +
                ", to=" + to +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}
