package com.forkan.expenses.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {
    boolean existsByCategory(String category);
    boolean existsByCategoryIgnoreCase(String category);

    @Modifying
    @Query("update Expense expense set expense.category = :newName where lower(expense.category) = lower(:oldName)")
    int renameCategoryIgnoreCase(@Param("oldName") String oldName, @Param("newName") String newName);
}
