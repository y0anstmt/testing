package org.example.infrastructure;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.eclipse.microprofile.config.ConfigProvider;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

/**
 * Testcontainers resource that provides a REAL PostgreSQL database for integration tests.
 * <p>
 * How it works:
 * 1. Before the Quarkus application starts for the test, {@link #start()} is called.
 * 2. A PostgreSQL Docker container is launched.
 * 3. The JDBC URL, username and password are returned as config overrides —
 * Quarkus picks them up and connects to this container instead of Dev Services.
 * 4. After all tests finish, {@link #stop()} shuts the container down.
 * <p>
 * Used via @WithTestResource(PostgreSQLTestResource.class) on a test class.
 */
public class PostgreSQLTestResource implements QuarkusTestResourceLifecycleManager {

    private static final PostgreSQLContainer<?> POSTGRES = createContainer();
    private static final String TESTCONTAINERS_ENABLED_KEY = "testcontainers.enabled";

    @SuppressWarnings("resource")
    private static PostgreSQLContainer<?> createContainer() {
        var config = ConfigProvider.getConfig();
        var image = config.getValue("testcontainers.postgres.image", String.class);
        var dbName = config.getValue("testcontainers.postgres.db-name", String.class);
        var username = config.getValue("testcontainers.postgres.username", String.class);
        var password = config.getValue("testcontainers.postgres.password", String.class);

        return new PostgreSQLContainer<>(DockerImageName.parse(image))
                .withDatabaseName(dbName)
                .withUsername(username)
                .withPassword(password);
    }

    /**
     * Called once BEFORE Quarkus starts for the integration test.
     *
     * @return config properties that override application.properties for this test.
     */
    @Override
    public Map<String, String> start() {
        var config = ConfigProvider.getConfig();
        var testcontainersEnabled = config.getOptionalValue(TESTCONTAINERS_ENABLED_KEY, Boolean.class)
                .orElse(true);

        if (!testcontainersEnabled) {
            // Use datasource values from src/test/resources/application.properties.
            return Map.of();
        }

        POSTGRES.start();

        return Map.of(
                // Dynamic values only — only available after the container has started.
                // Static overrides (devservices.enabled, database.generation) live in
                // src/test/resources/application.properties and are picked up automatically.
                "quarkus.datasource.jdbc.url", POSTGRES.getJdbcUrl(),
                "quarkus.datasource.username", POSTGRES.getUsername(),
                "quarkus.datasource.password", POSTGRES.getPassword()
        );
    }

    /**
     * Called once AFTER all integration tests in the class finish.
     */
    @Override
    public void stop() {
        if (POSTGRES.isRunning()) {
            POSTGRES.stop();
        }
    }

}
