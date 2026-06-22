package com.softlend.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 15)
    private String mobile;

    @Column(nullable = false, length = 10)
    private String pan;

    @Column(name = "cibil_score")
    private Integer cibilScore;

    @Column(name = "score_fetched_at")
    private LocalDateTime scoreFetchedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Customer() {
    }

    public Customer(String name, String mobile, String pan) {
        this.name = name;
        this.mobile = mobile;
        this.pan = pan;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPan() {
        return pan;
    }

    public void setPan(String pan) {
        this.pan = pan;
    }

    public Integer getCibilScore() {
        return cibilScore;
    }

    public void setCibilScore(Integer cibilScore) {
        this.cibilScore = cibilScore;
    }

    public LocalDateTime getScoreFetchedAt() {
        return scoreFetchedAt;
    }

    public void setScoreFetchedAt(LocalDateTime scoreFetchedAt) {
        this.scoreFetchedAt = scoreFetchedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
