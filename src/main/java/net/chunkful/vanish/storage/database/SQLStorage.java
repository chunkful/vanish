/*
 * vanish
 * Copyright (C) 2026 MCMDEV
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package net.chunkful.vanish.storage.database;

import com.google.common.base.Preconditions;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.chunkful.vanish.config.Config;
import org.bukkit.Bukkit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.Closeable;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;
import java.util.UUID;
import java.util.stream.Stream;

public final class SQLStorage extends AbstractDatabaseStorage {

    private static final String STATEMENT_DDL = "CREATE TABLE IF NOT EXISTS vanish (uuid VARCHAR(36) PRIMARY KEY, vanished BOOLEAN NOT NULL, level INTEGER)";
    private static final String STATEMENT_QUERY = "SELECT vanished, level FROM vanish WHERE uuid = ?";
    private static final String STATEMENT_SET_VANISHED = "UPDATE vanish SET vanished = ? WHERE uuid = ?";
    private static final String STATEMENT_SET_VANISH_OVERRIDE = "UPDATE vanish SET level = ? WHERE uuid = ?";
    private static final String STATEMENT_UNSET_VANISH_OVERRIDE = "UPDATE vanish SET level = null WHERE uuid = ?";
    private static final Logger LOGGER = LoggerFactory.getLogger(SQLStorage.class);

    private final DataSource dataSource;

    public SQLStorage(Config config, Path dataPath) {
        this.dataSource = createDatasource(config, dataPath);
    }

    @Override
    void initialize() {
        Preconditions.checkState(!Bukkit.isPrimaryThread(), "Cannot run database operations from the main thread.");

        try (Connection connection = dataSource.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(STATEMENT_DDL);
            preparedStatement.execute();
        } catch (SQLException e) {
            LOGGER.error("Failed to initialize database", e);
        }
    }

    @Override
    VanishRecord query(UUID uuid) {
        Preconditions.checkState(!Bukkit.isPrimaryThread(), "Cannot run database operations from the main thread.");

        try (Connection connection = dataSource.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(STATEMENT_QUERY);
            preparedStatement.setString(1, uuid.toString());
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (!resultSet.next()) {
                    return new VanishRecord(false, null);
                }

                boolean state = resultSet.getBoolean(1);
                int level = resultSet.getInt(2);
                return new VanishRecord(state, level);
            }
        } catch (SQLException exception) {
            LOGGER.error("Failed to check if player is vanished", exception);
            return null;
        }
    }

    @Override
    public boolean updateState(UUID uuid, boolean vanished) {
        Preconditions.checkState(!Bukkit.isPrimaryThread(), "Cannot run database operations from the main thread.");

        try (Connection connection = dataSource.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(STATEMENT_SET_VANISHED);
            preparedStatement.setBoolean(1, vanished);
            preparedStatement.setString(2, uuid.toString());
            preparedStatement.executeUpdate();

            return true;
        } catch (SQLException exception) {
            LOGGER.error("Failed to update player vanish state", exception);
            return false;
        }
    }

    @Override
    public boolean updateLevel(UUID uuid, Integer level) {
        Preconditions.checkState(!Bukkit.isPrimaryThread(), "Cannot run database operations from the main thread.");

        try (Connection connection = dataSource.getConnection()) {
            PreparedStatement preparedStatement;
            if (level == null) {
                preparedStatement = connection.prepareStatement(STATEMENT_UNSET_VANISH_OVERRIDE);
                preparedStatement.setString(1, uuid.toString());
            } else {
                preparedStatement = connection.prepareStatement(STATEMENT_SET_VANISH_OVERRIDE);
                preparedStatement.setInt(1, level);
                preparedStatement.setString(2, uuid.toString());
            }
            preparedStatement.executeUpdate();

            return true;
        } catch (SQLException exception) {
            LOGGER.error("Failed to update player vanish state", exception);
            return false;
        }
    }

    @Override
    public boolean supportsOfflinePlayers() {
        return true;
    }

    @Override
    public void close() throws IOException {
        super.close();

        if (dataSource instanceof Closeable closeable) {
            closeable.close();
        }
    }

    private DataSource createDatasource(Config config, Path dataPath) {
        URLClassLoader driverClassLoader = new URLClassLoader(getAdditionalDrivers(dataPath), getClass().getClassLoader());

        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(driverClassLoader);
            Properties storageProperties = new Properties();
            storageProperties.putAll(config.storage().properties());

            HikariConfig hikariConfig = new HikariConfig(storageProperties);
            hikariConfig.setJdbcUrl(config.storage().connectionString());
            hikariConfig.setUsername(config.storage().username());
            hikariConfig.setPassword(config.storage().password());

            return new HikariDataSource(hikariConfig);
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    private URL[] getAdditionalDrivers(Path dataPath) {
        Path driversPath = dataPath.resolve("drivers");
        if (!Files.exists(driversPath) || !Files.isDirectory(driversPath)) {
            return new URL[0];
        }

        try (Stream<Path> driversStream = Files.list(driversPath)) {
            return driversStream.map(path -> {
                        try {
                            return path.toUri().toURL();
                        } catch (MalformedURLException e) {
                            LOGGER.warn("Failed to load driver from {}", path, e);
                            return null;
                        }
                    }).filter(Objects::nonNull)
                    .peek(url -> LOGGER.info("Loaded additional driver {}", url))
                    .toArray(URL[]::new);
        } catch (IOException e) {
            LOGGER.warn("Failed to load additional drivers", e);
            return new URL[0];
        }
    }
}
