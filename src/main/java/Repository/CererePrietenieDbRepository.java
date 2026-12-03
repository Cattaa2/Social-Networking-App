package Repository;

import domain.CererePrietenie;
import domain.RequestStatus;
import exceptions.RepoException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie>{
    private final String url;
    private final String username;
    private final String password;

    /**
     * Constructs a new database repository for friend requests.
     *
     * @param url      the JDBC connection URL
     * @param username the database username
     * @param password the database password
     */
    public CererePrietenieDbRepository(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    private CererePrietenie extractEntity(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        Integer fromId = rs.getInt("from_id");
        Integer toId = rs.getInt("to_id");
        RequestStatus status = RequestStatus.valueOf(rs.getString("status"));
        LocalDateTime date = rs.getTimestamp("date").toLocalDateTime();
        return new CererePrietenie(id, fromId, toId, status, date);
    }

    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul nu poate fi null!");
        }
        String sql = "SELECT * FROM friend_requests WHERE id = ?";
        try(Connection conn = DriverManager.getConnection(url, username, password);
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1,id);
            try(ResultSet rs = ps.executeQuery()){
                if(rs.next()){
                    return Optional.of(extractEntity(rs));
                }
            }
        }catch(SQLException e){
            throw new RepoException("Eroare la cautarea cererii de prietenie: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Iterable<CererePrietenie> findAll() {
        List<CererePrietenie> requests = new ArrayList<>();
        String sql = "SELECT * FROM friend_requests ORDER BY date DESC";
        try(Connection connection = DriverManager.getConnection(url,username,password);
            PreparedStatement ps = connection.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()){

            while(rs.next()){
                requests.add(extractEntity(rs));
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la citirea cererilor de prietenie: " + e.getMessage());
        }
        return requests;
    }

    @Override
    public CererePrietenie save(CererePrietenie entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null!");
        }
        if (entity.getId() != null && findOne(entity.getId()).isPresent()) {
            return entity;
        }
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try(Connection connection = DriverManager.getConnection(url,username,password);
            PreparedStatement ps = connection.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            ps.setInt(1,entity.getFrom());
            ps.setInt(2,entity.getTo());
            ps.setString(3,entity.getStatus().name());
            ps.setTimestamp(4,Timestamp.valueOf(entity.getDate()));
            ps.executeUpdate();
            try( ResultSet keys = ps.getGeneratedKeys()){
                if(keys.next()){
                    entity.setId(keys.getLong(1));
                }
            }
                return null;
        } catch (SQLException e) {
            throw new RepoException("Eroare la salvarea cererii de prietenie: " + e.getMessage());
        }
    }

    @Override
    public Optional<CererePrietenie> delete(Long id) {
        if(id == null) {
            throw new IllegalArgumentException("ID-ul nu poate fi null!");
        }
        Optional<CererePrietenie> existing = findOne(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        String sql = "DELETE FROM friend_requests WHERE id = ?";
        try(Connection connection = DriverManager.getConnection(url,username,password);
            PreparedStatement ps = connection.prepareStatement(sql)){
            ps.setLong(1,id);
            ps.executeUpdate();
            return existing;
        } catch (SQLException e) {
            throw new RepoException("Eroare la stergerea cererii de prietenie: " + e.getMessage());
        }
    }

    @Override
    public Optional<CererePrietenie> update(CererePrietenie entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null!");
        }
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ?";
        try(Connection connection = DriverManager.getConnection(url,username,password);
            PreparedStatement ps = connection.prepareStatement(sql)){
            ps.setString(1,entity.getStatus().name());
            ps.setLong(2,entity.getId());
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                return Optional.empty();
            }
            return Optional.of(entity);
        } catch (SQLException e) {
            throw new RepoException("Eroare la actualizarea cererii de prietenie: " + e.getMessage());
        }
    }
}
