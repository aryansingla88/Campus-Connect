package com.campus.Campus_Connect.features.event.service.impl;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EventPublicVisibilityMigrationTest {

    @Test
    void migrationClearsPublicRowsAndLeavesRestrictedRowsUntouched() throws Exception {
        String database = "event_visibility_" + UUID.randomUUID().toString().replace("-", "");
        try (var connection = DriverManager.getConnection(
                "jdbc:h2:mem:" + database + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1")) {
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE TABLE events (id INT PRIMARY KEY, visibility_type VARCHAR(20) NOT NULL, visibility_value VARCHAR(255))");
                statement.execute("INSERT INTO events VALUES (1, 'PUBLIC', 'legacy-value')");
                statement.execute("INSERT INTO events VALUES (2, 'CLUB', '0012')");
            }

            String migration = Files.readString(Path.of(
                    "src/main/resources/db/migration/V39__normalize_event_public_visibility.sql"));
            try (var statement = connection.createStatement()) {
                for (String command : migration.split(";")) {
                    if (!command.isBlank()) statement.execute(command);
                }
                try (ResultSet rows = statement.executeQuery(
                        "SELECT id, visibility_type, visibility_value FROM events ORDER BY id")) {
                    rows.next();
                    assertEquals(1, rows.getInt("id"));
                    assertNull(rows.getString("visibility_type"));
                    assertNull(rows.getString("visibility_value"));
                    rows.next();
                    assertEquals(2, rows.getInt("id"));
                    assertEquals("CLUB", rows.getString("visibility_type"));
                    assertEquals("0012", rows.getString("visibility_value"));
                }
            }
        }
    }
}
