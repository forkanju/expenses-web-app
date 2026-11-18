package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.SplitType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TripExpenseResponse(
        Long id,
        Long tripId,
        Long paidByMemberId,
        String paidByMemberName,
        String paidByPictureUrl,
        Long createdByUserId,
        String createdByUserName,
        String title,
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        String note,
        LocalDate expenseDate,
        SplitType splitType,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean canEdit,
        boolean canDelete,
        List<TripExpenseSplitResponse> splits
) {
}
