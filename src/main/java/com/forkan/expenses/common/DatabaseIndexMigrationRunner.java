package com.forkan.expenses.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ensures legacy single-column unique constraints on categories (e.g. categories(name))
 * are removed so each user can have their own category set under composite (user_id, name).
 */
@Component
public class DatabaseIndexMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseIndexMigrationRunner.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseIndexMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        dropLegacyUniqueIndexOnCategories();
    }

    private void dropLegacyUniqueIndexOnCategories() {
        try {
            // 1. Direct drop attempt for known Hibernate-generated unique index on categories(name)
            dropIndexQuietly("UKt8o6pivur7nn124jehx7cygw5");

            // 2. Query information_schema for any other single-column unique index on categories(name)
            String dbName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            if (dbName != null && !dbName.isBlank()) {
                List<String> oldUniqueIndexes = jdbcTemplate.query(
                        "SELECT DISTINCT INDEX_NAME FROM information_schema.statistics " +
                        "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'categories' AND COLUMN_NAME = 'name' " +
                        "AND NON_UNIQUE = 0 AND INDEX_NAME != 'PRIMARY'",
                        (rs, rowNum) -> rs.getString("INDEX_NAME"),
                        dbName
                );

                for (String indexName : oldUniqueIndexes) {
                    List<String> columns = jdbcTemplate.query(
                            "SELECT COLUMN_NAME FROM information_schema.statistics " +
                            "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'categories' AND INDEX_NAME = ?",
                            (rs, rowNum) -> rs.getString("COLUMN_NAME"),
                            dbName, indexName
                    );

                    // If this unique index only indexes 'name' (and NOT user_id), drop it
                    if (columns.size() == 1 && "name".equalsIgnoreCase(columns.get(0))) {
                        log.info("Found legacy single-column unique index '{}' on categories(name). Dropping...", indexName);
                        dropIndexQuietly(indexName);
                    }
                }
            }
        } catch (Exception e) {
            log.info("Database index migration check note: {}", e.getMessage());
        }
    }

    private void dropIndexQuietly(String indexName) {
        try {
            jdbcTemplate.execute("ALTER TABLE categories DROP INDEX `" + indexName + "`");
            log.info("Successfully dropped legacy unique index '{}' from categories table.", indexName);
        } catch (Exception e1) {
            try {
                jdbcTemplate.execute("ALTER TABLE categories DROP CONSTRAINT `" + indexName + "`");
                log.info("Successfully dropped legacy unique constraint '{}' from categories table.", indexName);
            } catch (Exception ignored) {
                // Index does not exist or already dropped
            }
        }
    }
}
