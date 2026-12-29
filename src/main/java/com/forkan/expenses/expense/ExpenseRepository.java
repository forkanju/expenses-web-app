package com.forkan.expenses.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {
    Optional<Expense> findByIdAndUserId(Long id, String userId);

    boolean existsByCategory(String category);
    boolean existsByCategoryIgnoreCase(String category);
    boolean existsByCategoryIgnoreCaseAndUserId(String category, String userId);

    boolean existsByProjectId(Long projectId);
    boolean existsByProjectIdAndUserId(Long projectId, String userId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Expense expense where expense.project.id = :projectId")
    int deleteByProjectId(@Param("projectId") Long projectId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Expense expense where expense.project.id = :projectId and expense.userId = :userId")
    int deleteByProjectIdAndUserId(@Param("projectId") Long projectId, @Param("userId") String userId);

    List<Expense> findAllByUserIdAndProjectIsNull(String userId);

    @Query("select e.project.id, count(e), count(distinct lower(e.category)), coalesce(sum(e.amount), 0) from Expense e where e.userId = :userId and e.project is not null group by e.project.id")
    List<Object[]> summarizeByProjectForUser(@Param("userId") String userId);

    @Query("select e.project.id, count(e), count(distinct lower(e.category)), coalesce(sum(e.amount), 0) from Expense e where e.project is not null group by e.project.id")
    List<Object[]> summarizeByProject();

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
