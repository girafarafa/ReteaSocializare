package Repository;
import domain.Exceptions.RepositoryException;
import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import domain.Validation.Validator;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FriendRequestDbRepository implements Repository<Long, FriendRequest> {
    private final Validator<FriendRequest> validator;
    private final String url; //locatia bd
    private final String username;
    private final String password;

    public FriendRequestDbRepository(Validator<FriendRequest> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    private FriendRequest extractFriendRequest(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        FriendRequestStatus status = FriendRequestStatus.valueOf(rs.getString("status"));
        LocalDateTime date = rs.getTimestamp("date").toLocalDateTime();

        User fromUser = new User(
                rs.getString("from_first_name"),
                rs.getString("from_last_name"),
                rs.getString("from_email"),
                rs.getString("from_password")
        );
        fromUser.setID(rs.getLong("from_id"));

        User toUser = new User(
                rs.getString("to_first_name"),
                rs.getString("to_last_name"),
                rs.getString("to_email"),
                rs.getString("to_password")
        );
        toUser.setID(rs.getLong("to_id"));

        FriendRequest request = new FriendRequest(fromUser, toUser, status, date);
        request.setID(id);
        return request;
    }

    //QUERY pentru selectarea prieteniei in bd
    private static final String BASE_SELECT = """
            SELECT fr.id, fr.status, fr.date,
                   u1.id AS from_id, u1.first_name AS from_first_name, u1.last_name AS from_last_name, u1.email AS from_email, u1.password AS from_password,
                   u2.id AS to_id, u2.first_name AS to_first_name, u2.last_name AS to_last_name, u2.email AS to_email, u2.password AS to_password
            FROM friend_requests fr
            JOIN users u1 ON fr.from_id = u1.id
            JOIN users u2 ON fr.to_id = u2.id
            """;

    //optional ca sa nu imi intoarca null
    //id friend request
    @Override
    public Optional<FriendRequest> find(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID cannot be null!");
        }
        String sql = BASE_SELECT + " WHERE fr.id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(extractFriendRequest(rs));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error while finding friend request: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Iterable<FriendRequest> findAll() {
        List<FriendRequest> requests = new ArrayList<>();
        String sql = BASE_SELECT + " ORDER BY fr.date DESC";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                requests.add(extractFriendRequest(rs));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error while loading friend requests: " + e.getMessage());
        }
        return requests;
    }


    @Override
    public FriendRequest save(FriendRequest entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null!");
        }
        validator.validate(entity);
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entity.getFrom().getID());
            ps.setLong(2, entity.getTo().getID());
            ps.setString(3, entity.getStatus().name());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getDate()));

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        entity.setID(generatedKeys.getLong(1));
                    }
                }
                return null; //daca a functionat bine returneaza null, altfel returneaza entitatea
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error while saving friend request: " + e.getMessage());
        }
        return entity;
    }

    @Override
    public FriendRequest delete(Long id) {
        throw new UnsupportedOperationException("Deleting friend requests is not supported!");
    }

    @Override
    public FriendRequest update(FriendRequest entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null!");
        }
        validator.validate(entity);
        if (entity.getID() == null) {
            return entity;
        }
        String sql = "UPDATE friend_requests SET status = ?, date = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getStatus().name());
            ps.setTimestamp(2, Timestamp.valueOf(entity.getDate()));
            ps.setLong(3, entity.getID());

            int affectedRows = ps.executeUpdate();
            return (affectedRows > 0) ? null : entity;
        } catch (SQLException e) {
            throw new RepositoryException("Database error while updating friend request: " + e.getMessage());
        }
    }
}