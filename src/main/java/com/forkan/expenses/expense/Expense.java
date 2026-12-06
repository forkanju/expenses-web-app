package com.forkan.expenses.expense;

import com.forkan.expenses.project.ExpenseProject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "expenses", indexes = {
        @Index(name = "idx_expenses_user_id", columnList = "user_id"),
        @Index(name = "idx_expenses_project_id", columnList = "project_id")
})
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", length = 64)
    private String userId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "project_id")
    private ExpenseProject project;

    private String title;
    private BigDecimal amount;
    private String category;
    private LocalDate expenseDate;
    private String note;

    protected Expense() { }

    public Expense(String title, BigDecimal amount, String category, LocalDate expenseDate, String note) {
        this(title, amount, category, expenseDate, note, null, null);
    }

    public Expense(String title, BigDecimal amount, String category, LocalDate expenseDate, String note, String userId) {
        this(title, amount, category, expenseDate, note, userId, null);
    }

    public Expense(String title, BigDecimal amount, String category, LocalDate expenseDate, String note, String userId, ExpenseProject project) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.expenseDate = expenseDate;
        this.note = note;
        this.userId = userId;
        this.project = project;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public ExpenseProject getProject() { return project; }
    public void setProject(ExpenseProject project) { this.project = project; }
    public String getTitle() { return title; }
    public BigDecimal getAmount() { return amount; }
    public String getCategory() { return category; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public String getNote() { return note; }

    public void update(String title, BigDecimal amount, String category, LocalDate expenseDate, String note) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.expenseDate = expenseDate;
        this.note = note;
    }

    public void update(String title, BigDecimal amount, String category, LocalDate expenseDate, String note, ExpenseProject project) {
        update(title, amount, category, expenseDate, note);
        this.project = project;
    }
}
