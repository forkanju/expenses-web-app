package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface TripExpenseSplitRepository extends JpaRepository<TripExpenseSplit, Long> {

    List<TripExpenseSplit> findByTripExpenseId(Long tripExpenseId);

    List<TripExpenseSplit> findByTripExpenseIdIn(Collection<Long> tripExpenseIds);

    List<TripExpenseSplit> findByTripMemberId(Long tripMemberId);

    @Modifying
    @Query("DELETE FROM TripExpenseSplit s WHERE s.tripExpenseId = :tripExpenseId")
    void deleteByTripExpenseId(@Param("tripExpenseId") Long tripExpenseId);

    boolean existsByTripMemberId(Long tripMemberId);

    @Query("SELECT COALESCE(SUM(s.shareAmount), 0) FROM TripExpenseSplit s " +
           "JOIN TripExpense e ON s.tripExpenseId = e.id " +
           "WHERE e.tripId = :tripId AND s.tripMemberId = :memberId")
    BigDecimal sumShareAmountByTripIdAndMemberId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);

    @Query("SELECT COALESCE(SUM(s.shareAmount), 0) FROM TripExpenseSplit s " +
           "JOIN TripExpense e ON s.tripExpenseId = e.id " +
           "WHERE e.tripId = :tripId")
    BigDecimal sumShareAmountByTripId(@Param("tripId") Long tripId);
}
