package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripSettlementPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface TripSettlementPaymentRepository extends JpaRepository<TripSettlementPayment, Long> {

    List<TripSettlementPayment> findByTripIdOrderByPaymentDateDescCreatedAtDesc(Long tripId);

    boolean existsByTripIdAndPayerMemberId(Long tripId, Long payerMemberId);

    boolean existsByTripIdAndReceiverMemberId(Long tripId, Long receiverMemberId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM TripSettlementPayment p WHERE p.tripId = :tripId AND (p.payerMemberId = :memberId OR p.receiverMemberId = :memberId)")
    void deleteByTripIdAndMemberId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM TripSettlementPayment p WHERE p.tripId = :tripId AND p.payerMemberId = :memberId")
    BigDecimal sumPaidByTripIdAndPayerMemberId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM TripSettlementPayment p WHERE p.tripId = :tripId AND p.receiverMemberId = :memberId")
    BigDecimal sumReceivedByTripIdAndReceiverMemberId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM TripSettlementPayment p WHERE p.tripId = :tripId")
    BigDecimal sumAmountByTripId(@Param("tripId") Long tripId);
}
