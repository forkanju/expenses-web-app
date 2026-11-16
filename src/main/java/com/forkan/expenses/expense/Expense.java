package com.forkan.expenses.expense;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "expenses", indexes = {
        @Index(name = "idx_expenses_user_id", columnList = "user_id")
})
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", length = 64)
    private String userId;

    private String title;
    private BigDecimal amount;
    private String category;
    private LocalDate expenseDate;
    private String note;

    protected Expense() { }

    public Expense(String title, BigDecimal amount, String category, LocalDate expenseDate, String note) {
        this(title, amount, category, expenseDate, note, null);
    }

    public Expense(String title, BigDecimal amount, String category, LocalDate expenseDate, String note, String userId) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.expenseDate = expenseDate;
        this.note = note;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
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
}
