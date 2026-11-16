package com.forkan.expenses.category;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "categories",
        indexes = {
                @Index(name = "idx_categories_user_id", columnList = "user_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_categories_user_name", columnNames = {"user_id", "name"})
        }
)
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", length = 64)
    private String userId;

    @Column(nullable = false, length = 50)
    private String name;

    protected Category() { }

    public Category(String name) {
        this(name, null);
    }

    public Category(String name, String userId) {
        this.name = name;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void rename(String name) { this.name = name; }
}
