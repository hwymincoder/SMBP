package com.hwymin.user.domain.entity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false)
    private UserType userType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus userStatus;

    @Column(name = "email_verified", nullable = false)
    private Boolean emailVerified;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(UUID id, String email, String passwordHash, String displayName, String bio, String avatarUrl, UserType userType, UserStatus userStatus, Boolean emailVerified, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.bio = bio;
        this.avatarUrl = avatarUrl;
        this.userType = userType;
        this.userStatus = userStatus;
        this.emailVerified = emailVerified;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** User mới lúc đăng ký: chưa xác minh email. id/createdAt/updatedAt do Hibernate gán khi INSERT. */
    public User(String email, String passwordHash, String displayName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.userType = UserType.NEW;
        this.userStatus = UserStatus.ACTIVE;
        this.emailVerified = false;
    }

    /** Email so khớp không phân biệt hoa/thường: lưu và tra cứu luôn qua hàm này. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isEmailVerified() {
        return Boolean.TRUE.equals(emailVerified);
    }

    public void verifyEmail() {
        this.emailVerified = true;
    }

    /** Chỉ tài khoản ACTIVE mới đăng nhập / làm mới token được; LOCKED, DISABLED thì không. */
    public boolean isActive() {
        return userStatus == UserStatus.ACTIVE;
    }

    /** null = giữ nguyên trường đó. Kiểm tra độ dài/định dạng là việc của api (đầu vào từ client). */
    public void updateProfile(String displayName, String bio, String avatarUrl) {
        if (displayName != null) {
            this.displayName = displayName;
        }
        if (bio != null) {
            this.bio = bio.isEmpty() ? null : bio;
        }
        if (avatarUrl != null) {
            this.avatarUrl = avatarUrl.isEmpty() ? null : avatarUrl;
        }
    }

    /** Có người bạn đầu tiên: feed thôi hiện system feed (bài người nổi tiếng) mà hiện bài của bạn bè. */
    public void markExisting() {
        this.userType = UserType.EXISTING;
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBio() {
        return bio;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public UserType getUserType() {
        return userType;
    }

    public UserStatus getUserStatus() {
        return userStatus;
    }

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
