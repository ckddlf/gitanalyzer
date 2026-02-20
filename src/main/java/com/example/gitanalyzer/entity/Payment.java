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
@Table(name = "payments")
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * Toss Payments 주문 ID
     */
    @Column(nullable = false, unique = true)
    private String orderId;
    
    /**
     * Toss Payments 결제 키
     */
    @Column(unique = true)
    private String paymentKey;
    
    /**
     * 사용자 GitHub ID
     */
    @Column(nullable = false)
    private String githubId;
    
    /**
     * 결제 금액
     */
    @Column(nullable = false)
    private Integer amount;
    
    /**
     * 결제 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;
    
    /**
     * 결제 방법 (카드, 계좌이체, 가상계좌 등)
     */
    private String method;
    
    /**
     * 구독 타입
     */
    @Enumerated(EnumType.STRING)
    private User.SubscriptionType subscriptionType;
    
    /**
     * 결제 요청 시간
     */
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    /**
     * 결제 승인 시간
     */
    private LocalDateTime approvedAt;
    
    /**
     * 결제 취소 시간
     */
    private LocalDateTime canceledAt;
    
    /**
     * 실패 사유
     */
    @Column(length = 500)
    private String failReason;
    
    /**
     * 결제 상태 Enum
     */
    public enum PaymentStatus {
        PENDING,    // 결제 대기
        READY,      // 결제 준비 (가상계좌 발급 등)
        IN_PROGRESS, // 결제 진행 중
        DONE,       // 결제 완료
        CANCELED,   // 결제 취소
        FAILED      // 결제 실패
    }
    
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = PaymentStatus.PENDING;
        }
    }
}




















