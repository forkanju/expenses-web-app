package com.forkan.expenses.expense;

import com.forkan.expenses.category.Category;
import com.forkan.expenses.category.CategoryRepository;
import com.forkan.expenses.project.ExpenseProject;
import com.forkan.expenses.project.ExpenseProjectService;
import com.forkan.expenses.security.AuthenticatedUserProvider;
import com.forkan.expenses.security.CurrentUser;
import com.forkan.expenses.security.LegacyDataMigrationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {
    private final ExpenseRepository repository;
    private final CategoryRepository categoryRepository;
    private final AuthenticatedUserProvider userProvider;
    private final LegacyDataMigrationService migrationService;
    private final ExpenseProjectService projectService;

    @Autowired
    public ExpenseController(ExpenseRepository repository,
                             CategoryRepository categoryRepository,
                             AuthenticatedUserProvider userProvider,
                             LegacyDataMigrationService migrationService,
                             ExpenseProjectService projectService) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.userProvider = userProvider;
        this.migrationService = migrationService;
        this.projectService = projectService;
    }

    public ExpenseController(ExpenseRepository repository,
                             CategoryRepository categoryRepository,
                             AuthenticatedUserProvider userProvider,
                             LegacyDataMigrationService migrationService) {
        this(repository, categoryRepository, userProvider, migrationService, null);
    }

    public ExpenseController(ExpenseRepository repository,
                             CategoryRepository categoryRepository,
                             AuthenticatedUserProvider userProvider) {
        this(repository, categoryRepository, userProvider, null, null);
    }

    public ExpenseController(ExpenseRepository repository, CategoryRepository categoryRepository) {
        this(repository, categoryRepository, null, null, null);
    }

    @GetMapping
    public List<ExpenseResponse> getAll(@RequestParam(required = false) String category,
                                        @RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to,
                                        @RequestParam(required = false) Long projectId,
                                        @RequestParam(required = false) String month) {
        Specification<Expense> spec = (root, query, builder) -> builder.conjunction();

        if (userProvider != null) {
            String userId = userProvider.getCurrentUserSub();
            spec = spec.and((root, query, builder) -> builder.equal(root.get("userId"), userId));
        }

        if (projectId != null) {
            spec = spec.and((root, query, builder) -> builder.equal(root.get("project").get("id"), projectId));
        }

        if (month != null && !month.isBlank()) {
            String normalizedMonth = month.trim();
            spec = spec.and((root, query, builder) -> builder.equal(root.get("project").get("projectMonth"), normalizedMonth));
        }

        if (category != null && !category.isBlank()) {
            String normalizedCategory = category.trim();
            spec = spec.and((root, query, builder) -> builder.equal(
                    builder.lower(root.get("category")),
                    normalizedCategory.toLowerCase(Locale.ROOT)
            ));
        }
        if (from != null) {
            spec = spec.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.get("expenseDate"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, builder) -> builder.lessThanOrEqualTo(root.get("expenseDate"), to));
        }
        return repository.findAll(spec).stream().map(ExpenseResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ExpenseResponse getOne(@PathVariable Long id) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return ExpenseResponse.from(findExpense(id, userId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        String categoryName = validateCategory(request.category(), userId);
        ExpenseProject project = resolveProjectForCreate(request, userId);
        Expense expense = new Expense(
                request.effectiveTitle(),
                request.amount(),
                categoryName,
                request.expenseDate(),
                request.note(),
                userId,
                project
        );
        return ExpenseResponse.from(repository.save(expense));
    }

    @PutMapping("/{id}")
    @Transactional
    public ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        Expense expense = findExpense(id, userId);
        String categoryName = validateCategory(request.category(), userId);
        ExpenseProject project = resolveProjectForUpdate(request, expense, userId);
        expense.update(request.effectiveTitle(), request.amount(), categoryName, request.expenseDate(), request.note(), project);
        return ExpenseResponse.from(repository.save(expense));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        repository.delete(findExpense(id, userId));
    }

    @GetMapping("/summary")
    public ExpenseSummary summary(@RequestParam(required = false) String category,
                                  @RequestParam(required = false) LocalDate from,
                                  @RequestParam(required = false) LocalDate to,
                                  @RequestParam(required = false) Long projectId,
                                  @RequestParam(required = false) String month) {
        List<ExpenseResponse> expenses = getAll(category, from, to, projectId, month);
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ExpenseResponse expense : expenses) {
            total = total.add(expense.amount());
            byCategory.merge(expense.category(), expense.amount(), BigDecimal::add);
        }
        return new ExpenseSummary(total, expenses.size(), byCategory);
    }

    private ExpenseProject resolveProjectForCreate(ExpenseRequest request, String userId) {
        if (projectService == null) {
            return null;
        }
        if (request.projectId() != null) {
            return projectService.findProjectForUser(request.projectId(), userId);
        }
        return projectService.findOrCreateDefaultProjectForDate(request.expenseDate(), userId);
    }

    private ExpenseProject resolveProjectForUpdate(ExpenseRequest request, Expense existing, String userId) {
        if (projectService == null) {
            return existing.getProject();
        }
        if (request.projectId() != null) {
            return projectService.findProjectForUser(request.projectId(), userId);
        }
        if (existing.getProject() != null) {
            return existing.getProject();
        }
        return projectService.findOrCreateDefaultProjectForDate(request.expenseDate(), userId);
    }

    private Expense findExpense(Long id, String userId) {
        if (userId != null) {
            java.util.Optional<Expense> found = repository.findByIdAndUserId(id, userId);
            if (found.isPresent()) {
                return found.get();
            }
            if (migrationService != null && userProvider != null) {
                java.util.Optional<CurrentUser> currentUser = userProvider.getCurrentUser();
                if (currentUser.isPresent() && migrationService.shouldMigrate(currentUser.get().sub(), currentUser.get().email())) {
                    java.util.Optional<Expense> legacyExpense = repository.findById(id).filter(e -> e.getUserId() == null);
                    if (legacyExpense.isPresent()) {
                        Expense exp = legacyExpense.get();
                        exp.setUserId(userId);
                        return repository.save(exp);
                    }
                }
            }
            throw new ResourceNotFoundException(id);
        }
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(id));
    }

    private String validateCategory(String category, String userId) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Please select a saved category");
        }

        String normalizedCategory = category.trim();
        if (userId != null) {
            return categoryRepository.findByNameIgnoreCaseAndUserId(normalizedCategory, userId)
                    .map(Category::getName)
                    .orElseThrow(() -> new IllegalArgumentException("Please select a saved category"));
        }

        return categoryRepository.findByNameIgnoreCase(normalizedCategory)
                .map(Category::getName)
                .orElseThrow(() -> new IllegalArgumentException("Please select a saved category"));
    }
}
