package com.forkan.expenses.project;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "expense_projects", indexes = {
        @Index(name = "idx_expense_projects_user_id", columnList = "user_id"),
        @Index(name = "idx_expense_projects_user_month", columnList = "user_id, project_month")
})
public class ExpenseProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", length = 64)
    private String userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "project_month", nullable = false, length = 7)
    private String projectMonth;

    @Column(length = 500)
    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal budget;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    protected ExpenseProject() {
    }

    public ExpenseProject(String name, String projectMonth, String description, String userId) {
        this(name, projectMonth, description, null, "ACTIVE", userId);
    }

    public ExpenseProject(String name, String projectMonth, String description,
                          BigDecimal budget, String status, String userId) {
        this.name = name;
        this.projectMonth = projectMonth;
        this.description = description;
        this.budget = budget;
        this.status = (status != null && !status.isBlank()) ? status : "ACTIVE";
        this.userId = userId;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null || this.status.isBlank()) {
            this.status = "ACTIVE";
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public String getProjectMonth() {
        return projectMonth;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void update(String name, String projectMonth, String description, BigDecimal budget, String status) {
        this.name = name;
        this.projectMonth = projectMonth;
        this.description = description;
        this.budget = budget;
        if (status != null && !status.isBlank()) {
            this.status = status;
        }
    }
}
