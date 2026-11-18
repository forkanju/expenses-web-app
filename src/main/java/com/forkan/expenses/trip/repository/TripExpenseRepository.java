package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface TripExpenseRepository extends JpaRepository<TripExpense, Long> {

    List<TripExpense> findByTripIdOrderByExpenseDateDescCreatedAtDesc(Long tripId);

    List<TripExpense> findByTripIdAndCategoryIdOrderByExpenseDateDescCreatedAtDesc(Long tripId, Long categoryId);

    List<TripExpense> findByTripIdAndPaidByMemberIdOrderByExpenseDateDescCreatedAtDesc(Long tripId, Long paidByMemberId);

    List<TripExpense> findByTripIdAndExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(Long tripId, LocalDate from, LocalDate to);

    boolean existsByTripIdAndPaidByMemberId(Long tripId, Long paidByMemberId);

    boolean existsByTripIdAndCategoryId(Long tripId, Long categoryId);

    long countByTripId(Long tripId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM TripExpense e WHERE e.tripId = :tripId")
    BigDecimal sumAmountByTripId(@Param("tripId") Long tripId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM TripExpense e WHERE e.tripId = :tripId AND e.paidByMemberId = :memberId")
    BigDecimal sumAmountByTripIdAndPaidByMemberId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);
}
