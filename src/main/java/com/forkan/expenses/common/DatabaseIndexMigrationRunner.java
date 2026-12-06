package com.forkan.expenses.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

            // Migration V4: Create Trip Manager module tables and indexes
            if (!isMigrationApplied(4)) {
                applyMigrationV4CreateTripManagerTablesAndIndexes();
                recordMigration(4, "Create Trip Manager tables and indexes");
            }

            // Migration V5: Create Personal Ledger module tables and indexes
            if (!isMigrationApplied(5)) {
                applyMigrationV5CreatePersonalLedgerTableAndIndexes();
                recordMigration(5, "Create Personal Ledger module tables and indexes");
            }

            // Migration V6: Create Ledger Payments for partial settlement and payment history
            if (!isMigrationApplied(6)) {
                applyMigrationV6CreateLedgerPaymentsAndPartialSettlement();
                recordMigration(6, "Create Ledger Payments for partial settlement and payment history");
            }

            // Migration V7: Add payment_type column to ledger_payments for additional loan/amount tracking
            if (!isMigrationApplied(7)) {
                applyMigrationV7AddPaymentTypeToLedgerPayments();
                recordMigration(7, "Add payment_type column to ledger_payments for additional loan tracking");
            }

            // Migration V8: Add expense_projects table and migrate existing expenses into month-based projects
            if (!isMigrationApplied(8)) {
                applyMigrationV8AddExpenseProjectsAndMigrateExistingExpenses();
                recordMigration(8, "Add expense_projects table and migrate existing expenses into month-based projects");
            }

            // Migration V9: Add budget and status columns to expense_projects
            if (!isMigrationApplied(9)) {
                applyMigrationV9AddBudgetAndStatusToExpenseProjects();
                recordMigration(9, "Add budget and status columns to expense_projects");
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

    private void applyMigrationV4CreateTripManagerTablesAndIndexes() {
        log.info("Applying Migration V4: Creating Trip Manager tables and indexes...");
        try {
            // 1. trips table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trips (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  name VARCHAR(100) NOT NULL," +
                    "  description VARCHAR(500)," +
                    "  destination VARCHAR(150)," +
                    "  start_date DATE," +
                    "  end_date DATE," +
                    "  created_by_user_id BIGINT NOT NULL," +
                    "  currency_code VARCHAR(10) NOT NULL DEFAULT 'BDT'," +
                    "  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // 2. trip_members table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_members (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_id BIGINT NOT NULL," +
                    "  user_id BIGINT NULL," +
                    "  display_name VARCHAR(100) NOT NULL," +
                    "  invited_email VARCHAR(255) NULL," +
                    "  target_budget DECIMAL(12, 2) NULL," +
                    "  role VARCHAR(20) NOT NULL DEFAULT 'MEMBER'," +
                    "  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  joined_at TIMESTAMP NULL" +
                    ")"
            );

            // 3. trip_categories table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_categories (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_id BIGINT NOT NULL," +
                    "  name VARCHAR(50) NOT NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // 4. trip_expenses table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_expenses (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_id BIGINT NOT NULL," +
                    "  paid_by_member_id BIGINT NOT NULL," +
                    "  created_by_user_id BIGINT NOT NULL," +
                    "  title VARCHAR(150)," +
                    "  amount DECIMAL(12, 2) NOT NULL," +
                    "  category_id BIGINT NOT NULL," +
                    "  note VARCHAR(500)," +
                    "  expense_date DATE NOT NULL," +
                    "  split_type VARCHAR(20) NOT NULL DEFAULT 'EQUAL'," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // 5. trip_expense_splits table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_expense_splits (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_expense_id BIGINT NOT NULL," +
                    "  trip_member_id BIGINT NOT NULL," +
                    "  share_amount DECIMAL(12, 2) NOT NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // 6. trip_settlement_payments table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_settlement_payments (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_id BIGINT NOT NULL," +
                    "  payer_member_id BIGINT NOT NULL," +
                    "  receiver_member_id BIGINT NOT NULL," +
                    "  amount DECIMAL(12, 2) NOT NULL," +
                    "  payment_date DATE NOT NULL," +
                    "  note VARCHAR(500)," +
                    "  recorded_by_user_id BIGINT NOT NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // 7. trip_invitations table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS trip_invitations (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  trip_id BIGINT NOT NULL," +
                    "  trip_member_id BIGINT NULL," +
                    "  invited_email VARCHAR(255) NULL," +
                    "  token VARCHAR(64) NOT NULL," +
                    "  status VARCHAR(20) NOT NULL DEFAULT 'PENDING'," +
                    "  expires_at TIMESTAMP NOT NULL," +
                    "  invited_by_user_id BIGINT NOT NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            // Indexes and constraints
            executeQuietly("CREATE INDEX idx_trips_created_by ON trips (created_by_user_id)");
            executeQuietly("CREATE INDEX idx_trips_status ON trips (status)");
            executeQuietly("CREATE INDEX idx_trip_members_trip ON trip_members (trip_id)");
            executeQuietly("CREATE INDEX idx_trip_members_user ON trip_members (user_id)");
            executeQuietly("CREATE UNIQUE INDEX uk_trip_categories_trip_name ON trip_categories (trip_id, name)");
            executeQuietly("CREATE INDEX idx_trip_expenses_trip ON trip_expenses (trip_id)");
            executeQuietly("CREATE INDEX idx_trip_expenses_payer ON trip_expenses (paid_by_member_id)");
            executeQuietly("CREATE INDEX idx_trip_expenses_category ON trip_expenses (category_id)");
            executeQuietly("CREATE INDEX idx_trip_splits_expense ON trip_expense_splits (trip_expense_id)");
            executeQuietly("CREATE INDEX idx_trip_splits_member ON trip_expense_splits (trip_member_id)");
            executeQuietly("CREATE UNIQUE INDEX uk_trip_splits_expense_member ON trip_expense_splits (trip_expense_id, trip_member_id)");
            executeQuietly("CREATE INDEX idx_trip_settlements_trip ON trip_settlement_payments (trip_id)");
            executeQuietly("CREATE INDEX idx_trip_settlements_payer ON trip_settlement_payments (payer_member_id)");
            executeQuietly("CREATE INDEX idx_trip_settlements_receiver ON trip_settlement_payments (receiver_member_id)");
            executeQuietly("CREATE UNIQUE INDEX uk_trip_invitations_token ON trip_invitations (token)");
            executeQuietly("CREATE INDEX idx_trip_invitations_trip ON trip_invitations (trip_id)");

            log.info("Migration V4: Trip Manager tables and indexes created successfully.");
        } catch (Exception e) {
            log.warn("Migration V4 warning: {}", e.getMessage());
        }
    }

    private void applyMigrationV5CreatePersonalLedgerTableAndIndexes() {
        log.info("Applying Migration V5: Creating Personal Ledger table and indexes...");
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS ledger_entries (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  user_id VARCHAR(64) NOT NULL," +
                    "  person_name VARCHAR(100) NOT NULL," +
                    "  type VARCHAR(20) NOT NULL," +
                    "  amount DECIMAL(12, 2) NOT NULL," +
                    "  entry_date DATE NOT NULL," +
                    "  due_date DATE NULL," +
                    "  status VARCHAR(20) NOT NULL DEFAULT 'PENDING'," +
                    "  note VARCHAR(500) NULL," +
                    "  settled_date DATE NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            executeQuietly("CREATE INDEX idx_ledger_user_id ON ledger_entries (user_id)");
            executeQuietly("CREATE INDEX idx_ledger_user_date ON ledger_entries (user_id, entry_date)");
            executeQuietly("CREATE INDEX idx_ledger_user_status ON ledger_entries (user_id, status)");

            log.info("Migration V5: Personal Ledger table and indexes created successfully.");
        } catch (Exception e) {
            log.warn("Migration V5 warning: {}", e.getMessage());
        }
    }

    private void applyMigrationV6CreateLedgerPaymentsAndPartialSettlement() {
        log.info("Applying Migration V6: Creating Ledger Payments and partial settlement support...");
        try {
            // 1. Add settled_amount column to ledger_entries if not present
            try {
                jdbcTemplate.execute("ALTER TABLE ledger_entries ADD COLUMN settled_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00");
            } catch (Exception ignored) {
                // Column might already exist
            }

            // 2. Create ledger_payments table
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS ledger_payments (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  ledger_entry_id BIGINT NOT NULL," +
                    "  user_id VARCHAR(64) NOT NULL," +
                    "  amount DECIMAL(12, 2) NOT NULL," +
                    "  payment_date DATE NOT NULL," +
                    "  note VARCHAR(500) NULL," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            executeQuietly("CREATE INDEX idx_ledger_payment_entry ON ledger_payments (ledger_entry_id)");
            executeQuietly("CREATE INDEX idx_ledger_payment_user ON ledger_payments (user_id)");

            // 3. For any existing settled entries without settled_amount set, set settled_amount = amount
            try {
                jdbcTemplate.execute("UPDATE ledger_entries SET settled_amount = amount WHERE status = 'SETTLED' AND settled_amount = 0.00");
            } catch (Exception ignored) {
            }

            log.info("Migration V6: Ledger Payments and partial settlement support applied successfully.");
        } catch (Exception e) {
            log.warn("Migration V6 warning: {}", e.getMessage());
        }
    }

    private void applyMigrationV7AddPaymentTypeToLedgerPayments() {
        log.info("Applying Migration V7: Adding payment_type to ledger_payments...");
        try {
            try {
                jdbcTemplate.execute("ALTER TABLE ledger_payments ADD COLUMN payment_type VARCHAR(20) NOT NULL DEFAULT 'SETTLEMENT'");
            } catch (Exception ignored) {
                // Column might already exist
            }
            log.info("Migration V7: payment_type column verified/added successfully.");
        } catch (Exception e) {
            log.warn("Migration V7 warning: {}", e.getMessage());
        }
    }

    private void applyMigrationV8AddExpenseProjectsAndMigrateExistingExpenses() {
        log.info("Applying Migration V8: Creating expense_projects and migrating existing expenses...");
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS expense_projects (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  user_id VARCHAR(64) NULL," +
                    "  name VARCHAR(100) NOT NULL," +
                    "  project_month VARCHAR(7) NOT NULL," +
                    "  description VARCHAR(500) NULL," +
                    "  budget DECIMAL(12, 2) NULL," +
                    "  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'," +
                    "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")"
            );

            try {
                jdbcTemplate.execute("ALTER TABLE expenses ADD COLUMN project_id BIGINT NULL");
            } catch (Exception ignored) {
                // Column might already exist
            }

            executeQuietly("CREATE INDEX idx_expense_projects_user_id ON expense_projects (user_id)");
            executeQuietly("CREATE INDEX idx_expense_projects_user_month ON expense_projects (user_id, project_month)");
            executeQuietly("CREATE INDEX idx_expenses_project_id ON expenses (project_id)");

            int migratedCount = migrateExpensesWithoutProject();
            log.info("Migration V8: expense_projects verified and {} existing expenses assigned to month projects.", migratedCount);
        } catch (Exception e) {
            log.warn("Migration V8 warning: {}", e.getMessage());
        }
    }

    private void applyMigrationV9AddBudgetAndStatusToExpenseProjects() {
        log.info("Applying Migration V9: Adding budget and status to expense_projects...");
        try {
            try {
                jdbcTemplate.execute("ALTER TABLE expense_projects ADD COLUMN budget DECIMAL(12, 2) NULL");
            } catch (Exception ignored) {
                // Column might already exist
            }
            try {
                jdbcTemplate.execute("ALTER TABLE expense_projects ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'");
            } catch (Exception ignored) {
                // Column might already exist
            }
            log.info("Migration V9: budget and status columns verified/added successfully.");
        } catch (Exception e) {
            log.warn("Migration V9 warning: {}", e.getMessage());
        }
    }

    /**
     * Safely assigns any existing expenses without a project_id into a project created
     * for their expense_date's month (grouped by user_id and YYYY-MM). Never deletes any record.
     */
    public int migrateExpensesWithoutProject() {
        List<UnassignedExpenseRow> rows = jdbcTemplate.query(
                "SELECT id, user_id, expense_date FROM expenses WHERE project_id IS NULL",
                (rs, rowNum) -> {
                    java.sql.Date sqlDate = rs.getDate("expense_date");
                    LocalDate date = sqlDate != null ? sqlDate.toLocalDate() : LocalDate.now();
                    return new UnassignedExpenseRow(rs.getLong("id"), rs.getString("user_id"), date);
                }
        );

        if (rows.isEmpty()) {
            return 0;
        }

        DateTimeFormatter monthLabelFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        Map<UserMonthKey, List<Long>> groupedIds = new LinkedHashMap<>();
        for (UnassignedExpenseRow row : rows) {
            String monthKey = String.format("%04d-%02d", row.expenseDate().getYear(), row.expenseDate().getMonthValue());
            groupedIds.computeIfAbsent(new UserMonthKey(row.userId(), monthKey), ignored -> new ArrayList<>())
                    .add(row.id());
        }

        int totalUpdated = 0;
        for (Map.Entry<UserMonthKey, List<Long>> entry : groupedIds.entrySet()) {
            String userId = entry.getKey().userId();
            String monthKey = entry.getKey().monthKey();
            String projectName = YearMonth.parse(monthKey).format(monthLabelFormatter);

            Long projectId = findOrCreateMigrationProject(userId, monthKey, projectName);
            List<Long> expenseIds = entry.getValue();

            jdbcTemplate.batchUpdate(
                    "UPDATE expenses SET project_id = ? WHERE id = ?",
                    expenseIds,
                    expenseIds.size(),
                    (ps, expenseId) -> {
                        ps.setLong(1, projectId);
                        ps.setLong(2, expenseId);
                    }
            );
            totalUpdated += expenseIds.size();
        }
        return totalUpdated;
    }

    private Long findOrCreateMigrationProject(String userId, String monthKey, String projectName) {
        List<Long> existing = userId != null
                ? jdbcTemplate.query(
                        "SELECT id FROM expense_projects WHERE user_id = ? AND project_month = ? AND LOWER(name) = LOWER(?) ORDER BY id ASC",
                        (rs, rowNum) -> rs.getLong("id"),
                        userId, monthKey, projectName)
                : jdbcTemplate.query(
                        "SELECT id FROM expense_projects WHERE user_id IS NULL AND project_month = ? AND LOWER(name) = LOWER(?) ORDER BY id ASC",
                        (rs, rowNum) -> rs.getLong("id"),
                        monthKey, projectName);

        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        String description = "Migrated expenses for " + projectName;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO expense_projects (user_id, name, project_month, description, status, created_at, updated_at) VALUES (?, ?, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                    new String[]{"id"}
            );
            if (userId != null) {
                ps.setString(1, userId);
            } else {
                ps.setNull(1, java.sql.Types.VARCHAR);
            }
            ps.setString(2, projectName);
            ps.setString(3, monthKey);
            ps.setString(4, description);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            return key.longValue();
        }
        throw new IllegalStateException("Failed to retrieve generated project id for " + monthKey);
    }

    private record UnassignedExpenseRow(Long id, String userId, LocalDate expenseDate) { }

    private record UserMonthKey(String userId, String monthKey) { }

    private void executeQuietly(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ignored) {
            // Index or constraint might already exist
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
