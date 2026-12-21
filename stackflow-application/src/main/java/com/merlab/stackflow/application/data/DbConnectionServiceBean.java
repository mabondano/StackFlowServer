/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.security.SecretCipher;
import com.merlab.stackflow.storage.dao.DbConnectionDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.DbConnections;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** {@link DbConnectionService} with JDBC drivers of MariaDB and PostgreSQL (F4.2 to F4.4). */
@ApplicationScoped
@Transactional // also around open: the owner of a connection is read lazily
public class DbConnectionServiceBean implements DbConnectionService {

    /** The secret text from which the key of {@link SecretCipher} comes. */
    public static final String SECRET_KEY = "stackflow.dbconnections.secret";

    /** Seconds to wait for a database to answer when connecting. */
    static final int CONNECT_SECONDS = 5;

    /** A host name, an IPv4 address or an IPv6 address in brackets: nothing that could change the JDBC URL. */
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.-]+|\\[[0-9A-Fa-f:.]+]");
    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_$-]+");

    private final DbConnectionDao connections;
    private final UserDao users;
    private final Optional<String> secret;

    @Inject
    public DbConnectionServiceBean(DbConnectionDao connections, UserDao users,
            @ConfigProperty(name = SECRET_KEY) Optional<String> secret) {
        this.connections = connections;
        this.users = users;
        this.secret = secret;
    }

    @Override
    public List<DbConnections> list(String username, boolean admin) {
        return admin ? connections.findAll() : connections.findByUser(user(username).getId());
    }

    @Override
    public DbConnections get(String username, boolean admin, long id) {
        DbConnections connection = connections.findById(id);
        if (connection == null || !admin && (connection.getUser() == null
                || !username.equals(connection.getUser().getUsername()))) {
            throw new NotFoundException("Database connection not found: " + id);
        }
        return connection;
    }

    @Override
    public DbConnections create(String username, Settings settings, String password) {
        check(settings);
        DbConnections connection = new DbConnections(user(username), settings.name().strip(), settings.type(),
                settings.host().strip(), settings.port(), settings.database().strip(), settings.user(),
                password == null ? null : cipher().encrypt(password));
        connections.save(connection);
        return connection;
    }

    @Override
    public DbConnections update(String username, boolean admin, long id, Settings settings, String password) {
        DbConnections connection = get(username, admin, id);
        check(settings);
        connection.setName(settings.name().strip());
        connection.setType(settings.type());
        connection.setHost(settings.host().strip());
        connection.setPort(settings.port());
        connection.setDatabase(settings.database().strip());
        connection.setLogin(settings.user());
        if (password != null) {
            connection.setPasswordEncrypted(cipher().encrypt(password));
        }
        connections.update(connection);
        return connection;
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        connections.delete(get(username, admin, id));
    }

    @Override
    public TestResult test(String username, boolean admin, long id) {
        long start = System.nanoTime();
        try (Connection connection = open(username, admin, id)) {
            long millis = (System.nanoTime() - start) / 1_000_000;
            var meta = connection.getMetaData();
            return new TestResult(true, "connected", millis,
                    meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion());
        } catch (SQLException ex) {
            return new TestResult(false, ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(),
                    null, null);
        }
    }

    @Override
    public Connection open(String username, boolean admin, long id) throws SQLException {
        Reach reach = reach(username, admin, id);
        Properties properties = new Properties();
        properties.setProperty("user", reach.login() == null ? "" : reach.login());
        if (reach.password() != null) {
            properties.setProperty("password", reach.password());
        }
        boolean maria = "MARIADB".equals(reach.type());
        properties.setProperty("connectTimeout", maria ? Integer.toString(CONNECT_SECONDS * 1000)
                : Integer.toString(CONNECT_SECONDS));
        String url = (maria ? "jdbc:mariadb://" : "jdbc:postgresql://") + reach.host() + ":" + reach.port() + "/"
                + reach.database();
        try {
            Connection connection = driver(maria ? "org.mariadb.jdbc.Driver" : "org.postgresql.Driver")
                    .connect(url, properties);
            if (connection == null) {
                throw new SQLException("The driver does not take " + url);
            }
            connection.setReadOnly(true);
            connection.setAutoCommit(false);
            return connection;
        } catch (SQLException ex) {
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            if (reach.password() != null && !reach.password().isEmpty()) {
                message = message.replace(reach.password(), "***"); // never the password, whatever the driver says
            }
            throw new SQLException(explain(reach.password() != null, message, ex.getSQLState()), ex.getSQLState());
        }
    }

    /** Without a password MariaDB may answer with a "GSS-API authentication exception", which nobody understands. */
    static String explain(boolean password, String message, String state) {
        boolean refused = message.contains("GSS") || message.contains("password") || state != null && state.startsWith("28");
        return password || !refused ? message
                : "The database did not let the user in; this connection has no password. It said: " + message;
    }

    /** Where and how to connect, read in one transaction. */
    private record Reach(String type, String host, int port, String database, String login, String password) {
    }

    private Reach reach(String username, boolean admin, long id) {
        DbConnections connection = get(username, admin, id);
        String password = connection.getPasswordEncrypted() == null ? null
                : cipher().decrypt(connection.getPasswordEncrypted());
        return new Reach(connection.getType(), connection.getHost(), connection.getPort(), connection.getDatabase(),
                connection.getLogin(), password);
    }

    private static Driver driver(String name) throws SQLException {
        try {
            return (Driver) Class.forName(name, true, DbConnectionServiceBean.class.getClassLoader())
                    .getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError ex) {
            throw new SQLException("The JDBC driver " + name + " is missing on this server");
        }
    }

    private SecretCipher cipher() {
        if (secret.isEmpty() || secret.get().strip().length() < SecretCipher.MIN_SECRET) {
            throw new CapabilityNotSupportedException("Database passwords cannot be stored or read: " + SECRET_KEY
                    + " (at least " + SecretCipher.MIN_SECRET + " characters) is not set in the configuration");
        }
        return new SecretCipher(secret.get());
    }

    private static void check(Settings settings) {
        if (!TYPES.contains(settings.type())) {
            throw invalid("type", "must be one of " + TYPES);
        }
        if (!HOST.matcher(settings.host().strip()).matches()) {
            throw invalid("host", "must be a host name or an address, without a scheme, port or path");
        }
        if (!DATABASE.matcher(settings.database().strip()).matches()) {
            throw invalid("database", "may only hold letters, digits, _, $ and -");
        }
    }

    private Users user(String username) {
        Users user = users.findByUsername(username);
        if (user == null) {
            throw new NotFoundException("User not found: " + username);
        }
        return user;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
