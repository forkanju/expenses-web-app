package com.forkan.expenses.expense;

import com.forkan.expenses.category.CategoryRepository;
import jakarta.validation.Valid;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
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

    public ExpenseController(ExpenseRepository repository, CategoryRepository categoryRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public List<ExpenseResponse> getAll(@RequestParam(required = false) String category,
                                        @RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to) {
        Specification<Expense> spec = (root, query, builder) -> builder.conjunction();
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
        return ExpenseResponse.from(findExpense(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request) {
        String categoryName = validateCategory(request.category());
        Expense expense = new Expense(request.title(), request.amount(), categoryName, request.expenseDate(), request.note());
        return ExpenseResponse.from(repository.save(expense));
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
        String categoryName = validateCategory(request.category());
        Expense expense = findExpense(id);
        expense.update(request.title(), request.amount(), categoryName, request.expenseDate(), request.note());
        return ExpenseResponse.from(repository.save(expense));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        repository.delete(findExpense(id));
    }

    @GetMapping("/summary")
    public ExpenseSummary summary(@RequestParam(required = false) String category,
                                  @RequestParam(required = false) LocalDate from,
                                  @RequestParam(required = false) LocalDate to) {
        List<ExpenseResponse> expenses = getAll(category, from, to);
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ExpenseResponse expense : expenses) {
            total = total.add(expense.amount());
            byCategory.merge(expense.category(), expense.amount(), BigDecimal::add);
        }
        return new ExpenseSummary(total, expenses.size(), byCategory);
    }

    private Expense findExpense(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(id));
    }

    private String validateCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Please select a saved category");
        }

        String normalizedCategory = category.trim();
        return categoryRepository.findByNameIgnoreCase(normalizedCategory)
                .map(com.forkan.expenses.category.Category::getName)
                .orElseThrow(() -> new IllegalArgumentException("Please select a saved category"));
    }
}
