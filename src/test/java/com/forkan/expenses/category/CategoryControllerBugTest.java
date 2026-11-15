package com.forkan.expenses.category;

import com.forkan.expenses.expense.Expense;
import com.forkan.expenses.expense.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
class CategoryControllerBugTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private CategoryController categoryController;

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        expenseRepository = mock(ExpenseRepository.class);
        categoryController = new CategoryController(categoryRepository, expenseRepository);
    }

    @Test
    @Transactional
    void testCategoryUpdateRenamesExpensesEvenWhenNameChangesOnlyInCase() {
        Category category = new Category("Food");
        // id is set by database, not settable in test

        when(categoryRepository.findById(1L)).thenReturn(java.util.Optional.of(category));
        when(categoryRepository.findByNameIgnoreCase("Food")).thenReturn(java.util.Optional.empty());
        when(categoryRepository.findByNameIgnoreCase("FOOD")).thenReturn(java.util.Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryRequest request = new CategoryRequest("FOOD");

        CategoryResponse result = categoryController.update(1L, request);

        verify(categoryRepository).findById(1L);
        verify(categoryRepository).findByNameIgnoreCase("FOOD");
        verify(expenseRepository).renameCategoryIgnoreCase("Food", "FOOD");
        verify(categoryRepository).save(category);

        assertEquals("FOOD", result.name());
    }

    @Test
    @Transactional
    void testCategoryUpdateRenamesExpensesWhenNameChangesCompletely() {
        Category category = new Category("Food");
        // id is set by database, not settable in test

        when(categoryRepository.findById(1L)).thenReturn(java.util.Optional.of(category));
        when(categoryRepository.findByNameIgnoreCase("Dinner")).thenReturn(java.util.Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryRequest request = new CategoryRequest("Dinner");

        CategoryResponse result = categoryController.update(1L, request);

        verify(categoryRepository).findById(1L);
        verify(categoryRepository).findByNameIgnoreCase("Dinner");
        verify(expenseRepository).renameCategoryIgnoreCase("Food", "Dinner");
        verify(categoryRepository).save(category);

        assertEquals("Dinner", result.name());
    }

    @Test
    @Transactional
    void testCategoryUpdateDoesNotRenameExpensesWhenNameIsSame() {
        Category category = new Category("Food");
        // id is set by database, not settable in test

        when(categoryRepository.findById(1L)).thenReturn(java.util.Optional.of(category));
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryRequest request = new CategoryRequest("Food");

        CategoryResponse result = categoryController.update(1L, request);

        verify(categoryRepository).findById(1L);
        verify(categoryRepository, never()).findByNameIgnoreCase(anyString());
        verify(expenseRepository, never()).renameCategoryIgnoreCase(anyString(), anyString());
        verify(categoryRepository).save(category);

        assertEquals("Food", result.name());
    }
}

record CategoryRequest(String name) { }
record CategoryResponse(String name) {
    static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getName());
    }
}