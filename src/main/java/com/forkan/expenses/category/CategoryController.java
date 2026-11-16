package com.forkan.expenses.category;

import com.forkan.expenses.expense.ExpenseRepository;
import com.forkan.expenses.security.AuthenticatedUserProvider;
import com.forkan.expenses.security.CurrentUser;
import com.forkan.expenses.security.LegacyDataMigrationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final AuthenticatedUserProvider userProvider;
    private final LegacyDataMigrationService migrationService;

    @Autowired
    public CategoryController(CategoryRepository categoryRepository,
                              ExpenseRepository expenseRepository,
                              AuthenticatedUserProvider userProvider,
                              LegacyDataMigrationService migrationService) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.userProvider = userProvider;
        this.migrationService = migrationService;
    }

    public CategoryController(CategoryRepository categoryRepository, ExpenseRepository expenseRepository) {
        this(categoryRepository, expenseRepository, null, null);
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        if (userProvider != null) {
            String userId = userProvider.getCurrentUserSub();
            if (migrationService != null) {
                migrationService.seedDefaultCategoriesIfEmpty(userId);
            }
            return categoryRepository.findAllByUserIdOrderByNameAsc(userId).stream()
                    .map(CategoryResponse::from)
                    .toList();
        }
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        String name = request.name().trim();
        if (userProvider != null) {
            String userId = userProvider.getCurrentUserSub();
            ensureNameIsAvailable(name, userId, null);
            return CategoryResponse.from(categoryRepository.save(new Category(name, userId)));
        }
        ensureNameIsAvailable(name, null, null);
        return CategoryResponse.from(categoryRepository.save(new Category(name)));
    }

    @PutMapping("/{id}")
    @Transactional
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        String name = request.name().trim();

        if (userProvider != null) {
            String userId = userProvider.getCurrentUserSub();
            Category category = findCategory(id, userId);

            if (!category.getName().equals(name)) {
                ensureNameIsAvailable(name, userId, id);
                expenseRepository.renameCategoryIgnoreCaseAndUserId(category.getName(), name, userId);
                category.rename(name);
            }
            return CategoryResponse.from(categoryRepository.save(category));
        }

        Category category = findCategory(id, null);
        if (!category.getName().equals(name)) {
            ensureNameIsAvailable(name, null, id);
            expenseRepository.renameCategoryIgnoreCase(category.getName(), name);
            category.rename(name);
        }
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        if (userProvider != null) {
            String userId = userProvider.getCurrentUserSub();
            Category category = findCategory(id, userId);
            if (expenseRepository.existsByCategoryIgnoreCaseAndUserId(category.getName(), userId)) {
                throw new CategoryInUseException();
            }
            categoryRepository.delete(category);
            return;
        }

        Category category = findCategory(id, null);
        if (expenseRepository.existsByCategoryIgnoreCase(category.getName())) {
            throw new CategoryInUseException();
        }
        categoryRepository.delete(category);
    }

    private Category findCategory(Long id, String userId) {
        if (userId != null) {
            java.util.Optional<Category> found = categoryRepository.findByIdAndUserId(id, userId);
            if (found.isPresent()) {
                return found.get();
            }
            if (migrationService != null && userProvider != null) {
                java.util.Optional<CurrentUser> currentUser = userProvider.getCurrentUser();
                if (currentUser.isPresent() && migrationService.shouldMigrate(currentUser.get().sub(), currentUser.get().email())) {
                    java.util.Optional<Category> legacyCat = categoryRepository.findById(id).filter(c -> c.getUserId() == null);
                    if (legacyCat.isPresent()) {
                        Category cat = legacyCat.get();
                        cat.setUserId(userId);
                        return categoryRepository.save(cat);
                    }
                }
            }
            throw new CategoryNotFoundException(id);
        }
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    private void ensureNameIsAvailable(String name, String userId, Long excludeId) {
        if (userId != null) {
            categoryRepository.findByNameIgnoreCaseAndUserId(name, userId)
                    .filter(existing -> excludeId == null || !existing.getId().equals(excludeId))
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException("A category with this name already exists");
                    });
            return;
        }

        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> excludeId == null || !existing.getId().equals(excludeId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("A category with this name already exists");
                });
    }
}
