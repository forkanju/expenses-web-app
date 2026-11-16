package com.forkan.expenses.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Safe, versioned database migration runner.
 * Preserves all existing tables and records, never drops user data,
 * and tracks applied migrations in the schema_migrations table.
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
        runVersionedMigrations();
    }

    private void runVersionedMigrations() {
        try {
            ensureMigrationTable();

            // Migration V1: Create users table with unique google_sub constraint
            if (!isMigrationApplied(1)) {
                applyMigrationV1CreateUsersTable();
                recordMigration(1, "Create users table with unique google_sub");
            }

            // Migration V2: Drop legacy single-column unique index on categories(name)
            if (!isMigrationApplied(2)) {
                applyMigrationV2DropLegacyCategoryUniqueIndex();
                recordMigration(2, "Drop legacy single-column unique index on categories(name)");
            }

            // Migration V3: Ensure user_id columns and composite indexes on categories and expenses
            if (!isMigrationApplied(3)) {
                applyMigrationV3EnsureOwnershipColumnsAndIndexes();
                recordMigration(3, "Ensure user_id columns and composite indexes on categories and expenses");
            }

            log.info("Database versioned migrations completed successfully.");
        } catch (Exception e) {
            log.warn("Versioned database migration warning: {}", e.getMessage());
        }
    }

    private void ensureMigrationTable() {
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS schema_migrations (" +
                    "  version INT NOT NULL PRIMARY KEY," +
                    "  description VARCHAR(255) NOT NULL," +
                    "  applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );
        } catch (Exception e) {
            log.debug("Could not verify schema_migrations table: {}", e.getMessage());
        }
    }

    private boolean isMigrationApplied(int version) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM schema_migrations WHERE version = ?",
                    Integer.class,
                    version
            );
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void recordMigration(int version, String description) {
        try {
            jdbcTemplate.update(
                    "INSERT INTO schema_migrations (version, description, applied_at) VALUES (?, ?, CURRENT_TIMESTAMP)",
                    version, description
            );
            log.info("Recorded migration V{}: {}", version, description);
        } catch (Exception e) {
            log.debug("Note recording migration V{}: {}", version, e.getMessage());
        }
    }

    private void applyMigrationV1CreateUsersTable() {
        log.info("Applying Migration V1: Creating users table...");
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS users (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  google_sub VARCHAR(64) NOT NULL," +
                    "  email VARCHAR(255)," +
                    "  name VARCHAR(255)," +
                    "  picture_url VARCHAR(1024)," +
                    "  email_verified BOOLEAN DEFAULT TRUE," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  last_login_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  CONSTRAINT uk_users_google_sub UNIQUE (google_sub)" +
                    ")"
            );
            log.info("Migration V1: users table verified/created.");
        } catch (Exception e) {
            log.info("Migration V1 note: {}", e.getMessage());
        }
    }

    private void applyMigrationV2DropLegacyCategoryUniqueIndex() {
        log.info("Applying Migration V2: Dropping legacy unique index on categories(name)...");
        try {
            // Direct drop for known Hibernate-generated index
            dropIndexQuietly("UKt8o6pivur7nn124jehx7cygw5");

            // Query information_schema for any other single-column unique index on categories(name)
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

                    // If this index only indexes 'name' (and NOT user_id), drop it
                    if (columns.size() == 1 && "name".equalsIgnoreCase(columns.get(0))) {
                        log.info("Found legacy single-column unique index '{}' on categories(name). Dropping...", indexName);
                        dropIndexQuietly(indexName);
                    }
                }
            }
        } catch (Exception e) {
            log.info("Migration V2 note: {}", e.getMessage());
        }
    }

    private void applyMigrationV3EnsureOwnershipColumnsAndIndexes() {
        log.info("Applying Migration V3: Ensuring user_id columns and indexes...");
        try {
            // In MySQL/TiDB, ALTER TABLE ... ADD COLUMN IF NOT EXISTS or safe alter
            try {
                jdbcTemplate.execute("ALTER TABLE categories ADD COLUMN user_id VARCHAR(64) NULL");
            } catch (Exception ignored) {
                // Column already exists
            }

            try {
                jdbcTemplate.execute("ALTER TABLE expenses ADD COLUMN user_id VARCHAR(64) NULL");
            } catch (Exception ignored) {
                // Column already exists
            }

            // Ensure composite unique index on categories(user_id, name)
            try {
                jdbcTemplate.execute("CREATE UNIQUE INDEX uk_categories_user_name ON categories (user_id, name)");
            } catch (Exception ignored) {
                // Index already exists
            }

            // Ensure index on expenses(user_id)
            try {
                jdbcTemplate.execute("CREATE INDEX idx_expenses_user_id ON expenses (user_id)");
            } catch (Exception ignored) {
                // Index already exists
            }

            // Ensure index on categories(user_id)
            try {
                jdbcTemplate.execute("CREATE INDEX idx_categories_user_id ON categories (user_id)");
            } catch (Exception ignored) {
                // Index already exists
            }
            log.info("Migration V3: Ownership columns and indexes verified.");
        } catch (Exception e) {
            log.info("Migration V3 note: {}", e.getMessage());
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
