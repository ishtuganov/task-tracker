package ru.ulstu.tracker;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Задача 2: миграции Flyway создают все таблицы модели данных. */
@SpringBootTest
@Disabled
class DatabaseSchemaIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    @Test
    void migrations_createAllTables() {
        for (String table : new String[] {"users", "projects", "project_members", "tasks", "task_status_history"}) {
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
            assertNotNull(count, "таблица " + table + " должна существовать");
        }
    }

    @Test
    void flyway_appliedInitialMigration() {
        assertTrue(flyway.info().applied().length >= 1, "должна быть применена хотя бы одна миграция");
        assertNotNull(flyway.info().current());
    }
}
