package com.example.gitanalyzer.repository;

import com.example.gitanalyzer.entity.Payment;
import com.example.gitanalyzer.entity.Payment.PaymentStatus;
import com.example.gitanalyzer.entity.User.SubscriptionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    // ========== 기본 조회 ==========
    
    /**
     * 주문 ID로 결제 조회
     */
    Optional<Payment> findByOrderId(String orderId);
    
    /**
     * 결제 키로 결제 조회
     */
    Optional<Payment> findByPaymentKey(String paymentKey);
    
    /**
     * 주문 ID 존재 여부 확인
     */
    boolean existsByOrderId(String orderId);
    
    // ========== 사용자별 조회 ==========
    
    /**
     * 사용자별 결제 내역 조회 (최신순)
     */
    List<Payment> findByGithubIdOrderByCreatedAtDesc(String githubId);
    
    /**
     * 사용자별 결제 내역 조회 (페이징)
     */
    Page<Payment> findByGithubIdOrderByCreatedAtDesc(String githubId, Pageable pageable);
    
    /**
     * 사용자의 특정 상태 결제 조회
     */
    List<Payment> findByGithubIdAndStatus(String githubId, PaymentStatus status);
    
    /**
     * 사용자의 최근 결제 조회 (1개)
     */
    Optional<Payment> findFirstByGithubIdOrderByCreatedAtDesc(String githubId);
    
    /**
     * 사용자의 특정 구독 타입 결제 내역 조회
     */
    List<Payment> findByGithubIdAndSubscriptionType(String githubId, SubscriptionType subscriptionType);
    
    /**
     * 사용자의 성공한 결제만 조회
     */
    List<Payment> findByGithubIdAndStatusOrderByCreatedAtDesc(String githubId, PaymentStatus status);
    
    // ========== 통계 및 집계 ==========
    
    /**
     * 특정 기간 동안의 총 결제 금액
     */
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "AND p.createdAt BETWEEN :startDate AND :endDate")
    Long getTotalAmountByPeriod(
            @Param("startDate") LocalDateTime startDate, 
            @Param("endDate") LocalDateTime endDate);
    
    /**
     * 특정 기간 동안의 결제 건수
     */
    @Query("SELECT COUNT(p) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "AND p.createdAt BETWEEN :startDate AND :endDate")
    Long getPaymentCountByPeriod(
            @Param("startDate") LocalDateTime startDate, 
            @Param("endDate") LocalDateTime endDate);
    
    /**
     * 구독 타입별 결제 건수
     */
    @Query("SELECT p.subscriptionType, COUNT(p) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "GROUP BY p.subscriptionType")
    List<Object[]> getPaymentCountBySubscriptionType();
    
    /**
     * 사용자의 총 결제 금액
     */
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.githubId = :githubId " +
           "AND p.status = 'DONE'")
    Long getTotalAmountByUser(@Param("githubId") String githubId);
    
    /**
     * 사용자의 결제 건수
     */
    Long countByGithubIdAndStatus(String githubId, PaymentStatus status);
    
    // ========== 상태별 조회 ==========
    
    /**
     * 특정 상태의 모든 결제 조회
     */
    List<Payment> findByStatusOrderByCreatedAtDesc(PaymentStatus status);
    
    /**
     * 대기 중인 결제 조회 (10분 이상 된 것)
     */
    @Query("SELECT p FROM Payment p " +
           "WHERE p.status = 'PENDING' " +
           "AND p.createdAt < :thresholdTime")
    List<Payment> findStalePendingPayments(@Param("thresholdTime") LocalDateTime thresholdTime);
    
    /**
     * 실패한 결제 조회
     */
    List<Payment> findByStatusAndCreatedAtAfter(PaymentStatus status, LocalDateTime after);
    
    // ========== 결제 방법별 조회 ==========
    
    /**
     * 결제 방법별 통계
     */
    @Query("SELECT p.method, COUNT(p), SUM(p.amount) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "AND p.method IS NOT NULL " +
           "GROUP BY p.method")
    List<Object[]> getPaymentStatsByMethod();
    
    // ========== 일별/월별 통계 ==========
    
    /**
     * 오늘의 결제 건수 및 금액
     */
    @Query("SELECT COUNT(p), COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "AND DATE(p.createdAt) = CURRENT_DATE")
    Object[] getTodayStats();
    
    /**
     * 이번 달 결제 통계
     */
    @Query("SELECT COUNT(p), COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.status = 'DONE' " +
           "AND YEAR(p.createdAt) = YEAR(CURRENT_DATE) " +
           "AND MONTH(p.createdAt) = MONTH(CURRENT_DATE)")
    Object[] getMonthlyStats();
    
    // ========== 환불/취소 관련 ==========
    
    /**
     * 취소된 결제 조회
     */
    List<Payment> findByStatusAndCanceledAtIsNotNull(PaymentStatus status);
    
    /**
     * 특정 기간 내 취소된 결제 조회
     */
    @Query("SELECT p FROM Payment p " +
           "WHERE p.status = 'CANCELED' " +
           "AND p.canceledAt BETWEEN :startDate AND :endDate")
    List<Payment> getCanceledPaymentsByPeriod(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}