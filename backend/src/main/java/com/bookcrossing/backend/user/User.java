package com.bookcrossing.backend.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "app_user")
@BatchSize(size = 32)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "family_name", nullable = false)
    private String familyName;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private int rating;

    @Column(name = "total_exchanges", nullable = false)
    private int totalExchanges;

    @Column(name = "reliability_finalized_count", nullable = false)
    private int reliabilityFinalizedCount;

    @Column(name = "reliability_problem_count", nullable = false)
    private int reliabilityProblemCount;

    @Column(nullable = false)
    private boolean unreliable;

    @Column(name = "is_blocked", nullable = false)
    private boolean blocked;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UserRole role = UserRole.USER;

    @Column(name = "reg_date", nullable = false)
    private LocalDateTime regDate;

    public Long getId() {
        return id;
    }

    public String getFamilyName() {
        return familyName;
    }

    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public int getTotalExchanges() {
        return totalExchanges;
    }

    public void setTotalExchanges(int totalExchanges) {
        this.totalExchanges = totalExchanges;
    }

    public int getReliabilityFinalizedCount() {
        return reliabilityFinalizedCount;
    }

    public void setReliabilityFinalizedCount(int reliabilityFinalizedCount) {
        this.reliabilityFinalizedCount = reliabilityFinalizedCount;
    }

    public int getReliabilityProblemCount() {
        return reliabilityProblemCount;
    }

    public void setReliabilityProblemCount(int reliabilityProblemCount) {
        this.reliabilityProblemCount = reliabilityProblemCount;
    }

    public boolean isUnreliable() {
        return unreliable;
    }

    public void setUnreliable(boolean unreliable) {
        this.unreliable = unreliable;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public LocalDateTime getRegDate() {
        return regDate;
    }

    public void setRegDate(LocalDateTime regDate) {
        this.regDate = regDate;
    }
}
