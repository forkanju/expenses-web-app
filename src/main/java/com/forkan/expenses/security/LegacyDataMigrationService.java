package com.forkan.expenses.security;

import com.forkan.expenses.category.Category;
import com.forkan.expenses.category.CategoryRepository;
import com.forkan.expenses.expense.ExpenseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LegacyDataMigrationService {

    private static final Logger log = LoggerFactory.getLogger(LegacyDataMigrationService.class);

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;

    @Value("${app.legacy-migration.owner-sub:}")
    private String ownerSub;

    @Value("${app.legacy-migration.owner-email:}")
    private String ownerEmail;

    @Value("${app.legacy-migration.secret-key:}")
    private String migrationSecretKey;

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Food",
            "Transportation",
            "Housing",
            "Utilities",
            "Entertainment",
            "Health",
            "Shopping",
            "Other"
    );

    public LegacyDataMigrationService(ExpenseRepository expenseRepository, CategoryRepository categoryRepository) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
    }

    public boolean shouldMigrate(String userSub, String userEmail) {
        if (userSub == null && userEmail == null) {
            return false;
        }

        boolean subMatch = ownerSub != null && !ownerSub.isBlank() && ownerSub.trim().equals(userSub);
        boolean emailMatch = ownerEmail != null && !ownerEmail.isBlank() && ownerEmail.trim().equalsIgnoreCase(userEmail);

        return subMatch || emailMatch;
    }

    @Transactional
    public int migrateToUser(String targetSub) {
        if (targetSub == null || targetSub.isBlank()) {
            throw new IllegalArgumentException("Target user sub cannot be blank.");
        }

        long unassignedExpenses = expenseRepository.countByUserIdIsNull();
        long unassignedCategories = categoryRepository.countByUserIdIsNull();

        if (unassignedExpenses == 0 && unassignedCategories == 0) {
            log.info("No unassigned legacy records to migrate.");
            return 0;
        }

        int migratedCats = categoryRepository.claimUnassignedCategories(targetSub);
        int migratedExps = expenseRepository.claimUnassignedExpenses(targetSub);

        log.info("Successfully migrated legacy data to user '{}': {} categories, {} expenses.",
                targetSub, migratedCats, migratedExps);
        return migratedCats + migratedExps;
    }

    @Transactional
    public boolean claimWithSecretKey(String providedKey, String targetSub) {
        if (migrationSecretKey == null || migrationSecretKey.isBlank()) {
            log.warn("Migration secret key is not configured.");
            return false;
        }
        if (migrationSecretKey.equals(providedKey)) {
            migrateToUser(targetSub);
            return true;
        }
        log.warn("Invalid migration secret key provided.");
        return false;
    }

    @Transactional
    public void seedDefaultCategoriesIfEmpty(String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }

        long count = categoryRepository.countByUserId(userId);
        if (count == 0) {
            log.info("Initializing default categories for user '{}'", userId);
            for (String catName : DEFAULT_CATEGORIES) {
                try {
                    if (!categoryRepository.existsByNameIgnoreCaseAndUserId(catName, userId)) {
                        categoryRepository.save(new Category(catName, userId));
                    }
                } catch (Exception e) {
                    log.warn("Could not insert default category '{}' for user '{}': {}", catName, userId, e.getMessage());
                }
            }
        }
    }
}
