package com.example.gitanalyzer.service;

import com.example.gitanalyzer.dto.PaymentDto;
import com.example.gitanalyzer.entity.Payment;
import com.example.gitanalyzer.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 결제 통계 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentStatisticsService {
    
    private final PaymentRepository paymentRepository;
    
    /**
     * 전체 결제 통계 조회
     */
    public PaymentDto.PaymentStatistics getOverallStatistics() {
        Object[] todayStats = paymentRepository.getTodayStats();
        Object[] monthlyStats = paymentRepository.getMonthlyStats();
        
        Long todayCount = todayStats != null && todayStats[0] != null ? 
                ((Number) todayStats[0]).longValue() : 0L;
        Long todayAmount = todayStats != null && todayStats[1] != null ? 
                ((Number) todayStats[1]).longValue() : 0L;
        
        Long monthlyCount = monthlyStats != null && monthlyStats[0] != null ? 
                ((Number) monthlyStats[0]).longValue() : 0L;
        Long monthlyAmount = monthlyStats != null && monthlyStats[1] != null ? 
                ((Number) monthlyStats[1]).longValue() : 0L;
        
        List<Payment> allPayments = paymentRepository.findAll();
        
        long totalCount = allPayments.size();
        long successCount = allPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .count();
        long failedCount = allPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.FAILED)
                .count();
        long canceledCount = allPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.CANCELED)
                .count();
        
        Long totalAmount = allPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .mapToLong(Payment::getAmount)
                .sum();
        
        return PaymentDto.PaymentStatistics.builder()
                .totalCount(totalCount)
                .totalAmount(totalAmount)
                .successCount(successCount)
                .failedCount(failedCount)
                .canceledCount(canceledCount)
                .todayCount(todayCount)
                .todayAmount(todayAmount)
                .monthlyCount(monthlyCount)
                .monthlyAmount(monthlyAmount)
                .build();
    }
    
    /**
     * 사용자별 결제 통계
     */
    public PaymentDto.PaymentStatistics getUserStatistics(String githubId) {
        List<Payment> userPayments = paymentRepository.findByGithubIdOrderByCreatedAtDesc(githubId);
        
        long totalCount = userPayments.size();
        long successCount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .count();
        long failedCount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.FAILED)
                .count();
        long canceledCount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.CANCELED)
                .count();
        
        Long totalAmount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .mapToLong(Payment::getAmount)
                .sum();
        
        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        long todayCount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .filter(p -> p.getCreatedAt().isAfter(today))
                .count();
        
        Long todayAmount = userPayments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .filter(p -> p.getCreatedAt().isAfter(today))
                .mapToLong(Payment::getAmount)
                .sum();
        
        return PaymentDto.PaymentStatistics.builder()
                .totalCount(totalCount)
                .totalAmount(totalAmount)
                .successCount(successCount)
                .failedCount(failedCount)
                .canceledCount(canceledCount)
                .todayCount(todayCount)
                .todayAmount(todayAmount)
                .build();
    }
    
    /**
     * 구독 타입별 통계
     */
    public List<PaymentDto.SubscriptionTypeStats> getSubscriptionTypeStatistics() {
        List<Object[]> results = paymentRepository.getPaymentCountBySubscriptionType();
        
        return results.stream()
                .map(row -> PaymentDto.SubscriptionTypeStats.builder()
                        .subscriptionType(row[0].toString())
                        .count(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());
    }
    
    /**
     * 결제 방법별 통계
     */
    public List<PaymentDto.PaymentMethodStats> getPaymentMethodStatistics() {
        List<Object[]> results = paymentRepository.getPaymentStatsByMethod();
        
        return results.stream()
                .map(row -> PaymentDto.PaymentMethodStats.builder()
                        .method(row[0] != null ? row[0].toString() : "UNKNOWN")
                        .count(((Number) row[1]).longValue())
                        .totalAmount(((Number) row[2]).longValue())
                        .build())
                .collect(Collectors.toList());
    }
    
    /**
     * 특정 기간 결제 통계
     */
    public PaymentDto.PaymentStatistics getStatisticsByPeriod(
            LocalDateTime startDate, 
            LocalDateTime endDate) {
        
        Long totalAmount = paymentRepository.getTotalAmountByPeriod(startDate, endDate);
        Long totalCount = paymentRepository.getPaymentCountByPeriod(startDate, endDate);
        
        return PaymentDto.PaymentStatistics.builder()
                .totalCount(totalCount != null ? totalCount : 0L)
                .totalAmount(totalAmount != null ? totalAmount : 0L)
                .build();
    }
    
    /**
     * 사용자 결제 내역 조회 (페이징)
     */
    public PaymentDto.PaymentHistoryResponse getUserPaymentHistory(
            String githubId, 
            Pageable pageable) {
        
        Page<Payment> paymentPage = paymentRepository
                .findByGithubIdOrderByCreatedAtDesc(githubId, pageable);
        
        List<PaymentDto.PaymentDetailResponse> payments = paymentPage.getContent().stream()
                .map(this::convertToDetailResponse)
                .collect(Collectors.toList());
        
        Long totalAmount = paymentRepository.getTotalAmountByUser(githubId);
        
        return PaymentDto.PaymentHistoryResponse.builder()
                .totalCount((int) paymentPage.getTotalElements())
                .totalAmount(totalAmount != null ? totalAmount : 0L)
                .payments(payments)
                .build();
    }
    
    /**
     * 사용자 결제 내역 조회 (전체)
     */
    public PaymentDto.PaymentHistoryResponse getUserPaymentHistoryAll(String githubId) {
        List<Payment> payments = paymentRepository.findByGithubIdOrderByCreatedAtDesc(githubId);
        
        List<PaymentDto.PaymentDetailResponse> paymentDetails = payments.stream()
                .map(this::convertToDetailResponse)
                .collect(Collectors.toList());
        
        Long totalAmount = payments.stream()
                .filter(p -> p.getStatus() == Payment.PaymentStatus.DONE)
                .mapToLong(Payment::getAmount)
                .sum();
        
        return PaymentDto.PaymentHistoryResponse.builder()
                .totalCount(payments.size())
                .totalAmount(totalAmount)
                .payments(paymentDetails)
                .build();
    }
    
    /**
     * Payment 엔티티를 DetailResponse DTO로 변환
     */
    private PaymentDto.PaymentDetailResponse convertToDetailResponse(Payment payment) {
        return PaymentDto.PaymentDetailResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .paymentKey(payment.getPaymentKey())
                .amount(payment.getAmount())
                .status(payment.getStatus().toString())
                .method(payment.getMethod())
                .subscriptionType(payment.getSubscriptionType() != null ? 
                        payment.getSubscriptionType().toString() : null)
                .createdAt(payment.getCreatedAt())
                .approvedAt(payment.getApprovedAt())
                .canceledAt(payment.getCanceledAt())
                .failReason(payment.getFailReason())
                .build();
    }
    
    /**
     * 대기 중인 결제 정리 (10분 이상 된 것)
     */
    @Transactional
    public int cleanupStalePendingPayments() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(10);
        List<Payment> stalePayments = paymentRepository.findStalePendingPayments(threshold);
        
        int count = 0;
        for (Payment payment : stalePayments) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailReason("결제 시간 초과");
            paymentRepository.save(payment);
            count++;
        }
        
        log.info("Cleaned up {} stale pending payments", count);
        return count;
    }
}