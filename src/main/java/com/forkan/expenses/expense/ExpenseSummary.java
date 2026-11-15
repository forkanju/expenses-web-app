package com.forkan.expenses.expense;

import java.math.BigDecimal;
import java.util.Map;

public record ExpenseSummary(BigDecimal totalAmount, long totalItems, Map<String, BigDecimal> totalByCategory) { }
