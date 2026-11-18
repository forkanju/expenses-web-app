package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TripSettlementPaymentResponse(
        Long id,
        Long tripId,
        Long payerMemberId,
        String payerMemberName,
        String payerPictureUrl,
        Long receiverMemberId,
        String receiverMemberName,
        String receiverPictureUrl,
        BigDecimal amount,
        LocalDate paymentDate,
        String note,
        Long recordedByUserId,
        LocalDateTime createdAt
) {
}
