package com.forkan.expenses.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByNameAsc();
    Optional<Category> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);

    List<Category> findAllByUserIdOrderByNameAsc(String userId);
    Optional<Category> findByIdAndUserId(Long id, String userId);
    Optional<Category> findByNameIgnoreCaseAndUserId(String name, String userId);
    boolean existsByNameIgnoreCaseAndUserId(String name, String userId);
    long countByUserId(String userId);

    @Modifying
    @Query("update Category category set category.userId = :userId where category.userId is null")
    int claimUnassignedCategories(@Param("userId") String userId);

    long countByUserIdIsNull();
}
