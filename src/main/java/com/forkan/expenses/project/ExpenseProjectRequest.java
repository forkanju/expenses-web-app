package com.forkan.expenses.project;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ExpenseProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = 100, message = "Project name must be at most 100 characters")
        String name,

        @NotBlank(message = "Project month is required")
        @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "Project month must be in YYYY-MM format")
        String projectMonth,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @DecimalMin(value = "0.00", message = "Budget must be zero or greater")
        BigDecimal budget,

        String status
) {
    public ExpenseProjectRequest(String name, String projectMonth, String description) {
        this(name, projectMonth, description, null, null);
    }
}
