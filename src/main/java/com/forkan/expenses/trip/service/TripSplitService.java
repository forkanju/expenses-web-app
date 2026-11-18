package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.ExpenseSplitItem;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.SplitType;
import com.forkan.expenses.trip.exception.TripValidationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TripSplitService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal ONE_CENT = new BigDecimal("0.01");

    /**
     * Calculates, validates, and builds split entities for an expense.
     * Ensures split allocations sum EXACTLY to the original expense amount.
     */
    public List<TripExpenseSplit> calculateSplits(Long tripExpenseId,
                                                 BigDecimal totalAmount,
                                                 SplitType splitType,
                                                 List<Long> participantMemberIds,
                                                 List<ExpenseSplitItem> customSplits,
                                                 List<TripMember> activeTripMembers) {
        if (totalAmount == null || totalAmount.compareTo(ZERO) <= 0) {
            throw new TripValidationException("Expense amount must be greater than zero");
        }

        if (participantMemberIds == null || participantMemberIds.isEmpty()) {
            throw new TripValidationException("At least one trip member must be selected to share the expense");
        }

        // Validate that all participantMemberIds belong to the active trip members
        Set<Long> validMemberIds = activeTripMembers.stream()
                .map(TripMember::getId)
                .collect(Collectors.toSet());

        for (Long participantId : participantMemberIds) {
            if (!validMemberIds.contains(participantId)) {
                throw new TripValidationException("Participant with member ID " + participantId + " is not an active member of this trip");
            }
        }

        // Deduplicate participant list while maintaining order
        List<Long> distinctParticipants = participantMemberIds.stream().distinct().toList();
        int participantCount = distinctParticipants.size();

        List<TripExpenseSplit> splits = new ArrayList<>();
        BigDecimal normalizedTotal = totalAmount.setScale(2, RoundingMode.HALF_UP);

        if (SplitType.EQUAL.equals(splitType)) {
            // Equal split calculation: total / N
            BigDecimal baseShare = normalizedTotal.divide(BigDecimal.valueOf(participantCount), 2, RoundingMode.DOWN);
            BigDecimal distributedTotal = baseShare.multiply(BigDecimal.valueOf(participantCount));
            BigDecimal remainder = normalizedTotal.subtract(distributedTotal); // in cents, e.g. 0.02

            int remainderCents = remainder.multiply(BigDecimal.valueOf(100)).intValue();

            for (int i = 0; i < participantCount; i++) {
                Long memberId = distinctParticipants.get(i);
                BigDecimal share = baseShare;
                if (i < remainderCents) {
                    share = share.add(ONE_CENT);
                }
                splits.add(new TripExpenseSplit(tripExpenseId, memberId, share));
            }
        } else if (SplitType.CUSTOM_AMOUNT.equals(splitType)) {
            // Custom amount split: user specifies exact shares for selected participants
            if (customSplits == null || customSplits.isEmpty()) {
                throw new TripValidationException("Custom splits must be specified when using CUSTOM_AMOUNT split type");
            }

            Map<Long, BigDecimal> customMap = new LinkedHashMap<>();
            for (ExpenseSplitItem item : customSplits) {
                if (item.memberId() == null) {
                    throw new TripValidationException("Member ID is required for each custom split");
                }
                if (item.shareAmount() == null || item.shareAmount().compareTo(ZERO) < 0) {
                    throw new TripValidationException("Share amount for member " + item.memberId() + " cannot be negative");
                }
                customMap.put(item.memberId(), item.shareAmount().setScale(2, RoundingMode.HALF_UP));
            }

            // Verify all selected participants have a custom allocation
            BigDecimal customSum = ZERO;
            for (Long memberId : distinctParticipants) {
                BigDecimal share = customMap.get(memberId);
                if (share == null) {
                    throw new TripValidationException("Missing custom share allocation for selected member ID " + memberId);
                }
                customSum = customSum.add(share);
                splits.add(new TripExpenseSplit(tripExpenseId, memberId, share));
            }

            // Verify sum of custom splits equals the total amount exactly
            if (customSum.compareTo(normalizedTotal) != 0) {
                throw new TripValidationException(String.format(
                        "Sum of custom splits (৳%s) does not match the expense amount (৳%s)",
                        customSum.toPlainString(), normalizedTotal.toPlainString()
                ));
            }
        } else {
            throw new TripValidationException("Unsupported split type: " + splitType);
        }

        // Final sanity check: verify splits sum equals totalAmount exactly
        BigDecimal verifiedSum = splits.stream()
                .map(TripExpenseSplit::getShareAmount)
                .reduce(ZERO, BigDecimal::add);

        if (verifiedSum.compareTo(normalizedTotal) != 0) {
            throw new TripValidationException("Internal calculation error: Allocated shares do not equal expense amount");
        }

        return splits;
    }
}
