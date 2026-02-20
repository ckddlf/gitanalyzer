package com.example.gitanalyzer.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * GitHub user ID (unique)
     */
    @Column(nullable = false, unique = true)
    private String githubId;
    
    /**
     * GitHub username (login)
     */
    @Column(nullable = false)
    private String username;
    
    /**
     * 구독 타입
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionType subscriptionType;
    
    /**
     * 오늘 사용 횟수 (FREE 유저용)
     */
    @Column(nullable = false)
    private Integer todayUsageCount;
    
    /**
     * 마지막 사용 날짜 (FREE 유저용 - 일일 리셋)
     */
    private LocalDateTime lastUsageDate;
    
    /**
     * 24시간 구독 시작 시간 (DAILY 유저용)
     */
    private LocalDateTime dailySubscriptionStart;
    
    /**
     * 가입일
     */
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    /**
     * 수정일
     */
    private LocalDateTime updatedAt;
    
    /**
     * 구독 타입 Enum
     */
    public enum SubscriptionType {
        FREE,       // 무료 - 1일 1회
        MONTHLY,    // 월 구독 - 무제한
        DAILY       // 24시간 구독 - 24시간 무제한
    }
    
    /**
     * JPA 생성 시 자동 호출
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.subscriptionType == null) {
            this.subscriptionType = SubscriptionType.FREE;
        }
        if (this.todayUsageCount == null) {
            this.todayUsageCount = 0;
        }
    }
    
    /**
     * JPA 업데이트 시 자동 호출
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    
    /**
     * 사용 가능 여부 확인
     */
    public boolean canUseService() {
        LocalDateTime now = LocalDateTime.now();
        
        switch (subscriptionType) {
            case MONTHLY:
                // 월 구독자는 항상 사용 가능
                return true;
                
            case DAILY:
                // 24시간 구독 - 시작 시간으로부터 24시간 이내인지 확인
                if (dailySubscriptionStart == null) {
                    return false;
                }
                return now.isBefore(dailySubscriptionStart.plusHours(24));
                
            case FREE:
            default:
                // 무료 유저 - 오늘 사용 안 했으면 가능
                if (lastUsageDate == null) {
                    return true;
                }
                // 마지막 사용이 어제 이전이면 가능
                return lastUsageDate.toLocalDate().isBefore(now.toLocalDate());
        }
    }
    
    /**
     * 사용 횟수 증가
     */
    public void incrementUsage() {
        LocalDateTime now = LocalDateTime.now();
        
        // 날짜가 바뀌었으면 리셋
        if (lastUsageDate == null || !lastUsageDate.toLocalDate().equals(now.toLocalDate())) {
            this.todayUsageCount = 0;
        }
        
        this.todayUsageCount = (this.todayUsageCount == null ? 0 : this.todayUsageCount) + 1;
        this.lastUsageDate = now;
    }
    
    /**
     * 24시간 구독 활성화
     */
    public void activateDailySubscription() {
        this.subscriptionType = SubscriptionType.DAILY;
        this.dailySubscriptionStart = LocalDateTime.now();
    }
    
    /**
     * 월 구독 활성화
     */
    public void activateMonthlySubscription() {
        this.subscriptionType = SubscriptionType.MONTHLY;
        this.dailySubscriptionStart = null;
    }
    
    /**
     * 남은 시간 (24시간 구독자용)
     */
    public Long getRemainingHours() {
        if (subscriptionType != SubscriptionType.DAILY || dailySubscriptionStart == null) {
            return null;
        }
        
        LocalDateTime expiry = dailySubscriptionStart.plusHours(24);
        LocalDateTime now = LocalDateTime.now();
        
        if (now.isAfter(expiry)) {
            return 0L;
        }
        
        return java.time.Duration.between(now, expiry).toHours();
    }
}