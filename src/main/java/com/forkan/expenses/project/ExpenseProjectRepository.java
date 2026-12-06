package com.forkan.expenses.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExpenseProjectRepository extends JpaRepository<ExpenseProject, Long> {
    List<ExpenseProject> findAllByUserIdOrderByProjectMonthDescNameAsc(String userId);

    List<ExpenseProject> findAllByUserIdAndProjectMonthOrderByNameAsc(String userId, String projectMonth);

    List<ExpenseProject> findAllByOrderByProjectMonthDescNameAsc();

    List<ExpenseProject> findAllByProjectMonthOrderByNameAsc(String projectMonth);

    Optional<ExpenseProject> findByIdAndUserId(Long id, String userId);

    Optional<ExpenseProject> findByNameIgnoreCaseAndProjectMonthAndUserId(String name, String projectMonth, String userId);

    Optional<ExpenseProject> findByNameIgnoreCaseAndProjectMonthAndUserIdIsNull(String name, String projectMonth);

    Optional<ExpenseProject> findByNameIgnoreCaseAndProjectMonth(String name, String projectMonth);

    @Modifying
    @Query("update ExpenseProject p set p.userId = :userId where p.userId is null")
    int claimUnassignedProjects(@Param("userId") String userId);

    long countByUserIdIsNull();
}
