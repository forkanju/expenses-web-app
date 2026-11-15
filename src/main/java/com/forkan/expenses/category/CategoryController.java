package com.forkan.expenses.category;

import com.forkan.expenses.expense.ExpenseRepository;
import jakarta.validation.Valid;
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

    public CategoryController(CategoryRepository categoryRepository, ExpenseRepository expenseRepository) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        String name = request.name().trim();
        ensureNameIsAvailable(name);
        return CategoryResponse.from(categoryRepository.save(new Category(name)));
    }

    @PutMapping("/{id}")
    @Transactional
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        Category category = findCategory(id);
        String name = request.name().trim();

        if (!category.getName().equals(name)) {
            ensureNameIsAvailable(name, id);
            expenseRepository.renameCategoryIgnoreCase(category.getName(), name);
            category.rename(name);
        }

        return CategoryResponse.from(categoryRepository.save(category));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Category category = findCategory(id);
        if (expenseRepository.existsByCategoryIgnoreCase(category.getName())) {
            throw new CategoryInUseException();
        }
        categoryRepository.delete(category);
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    private void ensureNameIsAvailable(String name) {
        ensureNameIsAvailable(name, null);
    }

    private void ensureNameIsAvailable(String name, Long excludeId) {
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> excludeId == null || !existing.getId().equals(excludeId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("A category with this name already exists");
                });
    }
}
