package com.example.contacts;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ContactRepository {
    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS contacts (
                ID INTEGER PRIMARY KEY AUTOINCREMENT,
                firstName TEXT,
                lastName TEXT,
                email TEXT,
                address1 TEXT,
                address2 TEXT,
                city TEXT,
                state TEXT,
                zip TEXT,
                country TEXT,
                phone TEXT
            )
            """;

    @ConfigProperty(name = "contacts.db.url")
    String jdbcUrl;

    void onStart(@Observes StartupEvent ignored) {
        initializeSchema();
    }

    public List<Contact> findAll() {
        final String sql = "SELECT ID, firstName, lastName, email, address1, address2, city, state, zip, country, phone "
                + "FROM contacts ORDER BY ID";
        List<Contact> contacts = new ArrayList<>();

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                contacts.add(map(resultSet));
            }
            return contacts;
        } catch (SQLException e) {
            throw dbError("Unable to list contacts", e);
        }
    }

    public Optional<Contact> findById(long id) {
        final String sql = "SELECT ID, firstName, lastName, email, address1, address2, city, state, zip, country, phone "
                + "FROM contacts WHERE ID = ?";

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(resultSet));
            }
        } catch (SQLException e) {
            throw dbError("Unable to fetch contact " + id, e);
        }
    }

    public Contact create(Contact input) {
        final String sql = "INSERT INTO contacts (firstName, lastName, email, address1, address2, city, state, zip, country, phone) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, input);
            statement.executeUpdate();

            long id = readGeneratedId(statement, connection);
            return findById(id).orElseThrow(() -> new IllegalStateException("Created contact not found: " + id));
        } catch (SQLException e) {
            throw dbError("Unable to create contact", e);
        }
    }

    public Optional<Contact> update(long id, Contact input) {
        final String sql = "UPDATE contacts SET firstName = ?, lastName = ?, email = ?, address1 = ?, address2 = ?, "
                + "city = ?, state = ?, zip = ?, country = ?, phone = ? WHERE ID = ?";

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, input);
            statement.setLong(11, id);
            int updatedRows = statement.executeUpdate();
            if (updatedRows == 0) {
                return Optional.empty();
            }
            return findById(id);
        } catch (SQLException e) {
            throw dbError("Unable to update contact " + id, e);
        }
    }

    public boolean delete(long id) {
        final String sql = "DELETE FROM contacts WHERE ID = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw dbError("Unable to delete contact " + id, e);
        }
    }

    public void initializeSchema() {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE_TABLE_SQL);
        } catch (SQLException e) {
            throw dbError("Unable to initialize schema", e);
        }
    }

    private Connection openConnection() throws SQLException {
        ensureDbDirectory();
        return DriverManager.getConnection(jdbcUrl);
    }

    private void ensureDbDirectory() {
        final String prefix = "jdbc:sqlite:";
        if (!jdbcUrl.startsWith(prefix)) {
            return;
        }

        String location = jdbcUrl.substring(prefix.length());
        if (location.isBlank() || ":memory:".equals(location) || location.startsWith("file:")) {
            return;
        }

        Path dbPath = Path.of(location).toAbsolutePath().normalize();
        Path parent = dbPath.getParent();
        if (parent == null) {
            return;
        }

        try {
            Files.createDirectories(parent);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create database directory: " + parent, e);
        }
    }

    private void bind(PreparedStatement statement, Contact input) throws SQLException {
        statement.setString(1, input.getFirstName());
        statement.setString(2, input.getLastName());
        statement.setString(3, input.getEmail());
        statement.setString(4, input.getAddress1());
        statement.setString(5, input.getAddress2());
        statement.setString(6, input.getCity());
        statement.setString(7, input.getState());
        statement.setString(8, input.getZip());
        statement.setString(9, input.getCountry());
        statement.setString(10, input.getPhone());
    }

    private long readGeneratedId(PreparedStatement statement, Connection connection) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
        }

        try (Statement fallback = connection.createStatement();
             ResultSet resultSet = fallback.executeQuery("SELECT last_insert_rowid()")) {
            if (resultSet.next()) {
                return resultSet.getLong(1);
            }
        }

        throw new IllegalStateException("Unable to read generated ID for new contact");
    }

    private Contact map(ResultSet resultSet) throws SQLException {
        Contact contact = new Contact();
        contact.setId(resultSet.getLong("ID"));
        contact.setFirstName(resultSet.getString("firstName"));
        contact.setLastName(resultSet.getString("lastName"));
        contact.setEmail(resultSet.getString("email"));
        contact.setAddress1(resultSet.getString("address1"));
        contact.setAddress2(resultSet.getString("address2"));
        contact.setCity(resultSet.getString("city"));
        contact.setState(resultSet.getString("state"));
        contact.setZip(resultSet.getString("zip"));
        contact.setCountry(resultSet.getString("country"));
        contact.setPhone(resultSet.getString("phone"));
        return contact;
    }

    private RuntimeException dbError(String message, Exception e) {
        return new IllegalStateException(message, e);
    }
}
