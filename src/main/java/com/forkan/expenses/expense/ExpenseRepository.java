package com.forkan.expenses.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {
    Optional<Expense> findByIdAndUserId(Long id, String userId);

    boolean existsByCategory(String category);
    boolean existsByCategoryIgnoreCase(String category);
    boolean existsByCategoryIgnoreCaseAndUserId(String category, String userId);

    @Modifying
    @Query("update Expense expense set expense.category = :newName where lower(expense.category) = lower(:oldName)")
    int renameCategoryIgnoreCase(@Param("oldName") String oldName, @Param("newName") String newName);

    @Modifying
    @Query("update Expense expense set expense.category = :newName where lower(expense.category) = lower(:oldName) and expense.userId = :userId")
    int renameCategoryIgnoreCaseAndUserId(@Param("oldName") String oldName, @Param("newName") String newName, @Param("userId") String userId);

    @Modifying
    @Query("update Expense expense set expense.userId = :userId where expense.userId is null")
    int claimUnassignedExpenses(@Param("userId") String userId);

    long countByUserIdIsNull();
}
