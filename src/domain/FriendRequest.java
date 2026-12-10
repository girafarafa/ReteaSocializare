package domain;
import java.time.LocalDateTime;
import java.util.Objects;


public class FriendRequest extends Entity<Long>{
    private User from;
    private User to;
    private FriendRequestStatus status;
    private LocalDateTime date;

    public FriendRequest(User from, User to, FriendRequestStatus status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }


    public User getFrom() {
        return from;
    }

    public void setFrom(User from) {
        this.from = from;
    }

    public User getTo() {
        return to;
    }

    public void setTo(User to) {
        this.to = to;
    }

    public FriendRequestStatus getStatus() {
        return status;
    }

    public void setStatus(FriendRequestStatus status) {
        this.status = status;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FriendRequest that)) return false;
        return Objects.equals(getID(), that.getID());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getID());
    }

    @Override
    public String toString() {
        return "FriendRequest{" +
                "id=" + getID() +
                ", from=" + (from != null ? from.getFirstName() + " " + from.getLastName() : "null") +
                ", to=" + (to != null ? to.getFirstName() + " " + to.getLastName() : "null") +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}
