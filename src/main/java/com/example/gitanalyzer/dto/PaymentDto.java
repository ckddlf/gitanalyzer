package com.example.gitanalyzer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 결제 관련 DTO 모음
 */
public class PaymentDto {
    
    // ========================================
    // 결제 요청 DTO
    // ========================================
    
    /**
     * 결제 준비 요청 DTO
     * 프론트엔드 → 백엔드 (/api/payment/prepare)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentRequest {
        /**
         * 구독 타입 (DAILY, MONTHLY)
         */
        private String subscriptionType;
        
        /**
         * 결제 금액
         */
        private Integer amount;
        
        /**
         * 고객 이름
         */
        private String customerName;
        
        /**
         * 고객 이메일 (선택)
         */
        private String customerEmail;
        
        /**
         * 고객 전화번호 (선택)
         */
        private String customerMobilePhone;
    }
    
    /**
     * 결제 준비 응답 DTO
     * 백엔드 → 프론트엔드
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentPrepareResponse {
        /**
         * 주문 ID (Toss 결제창에 전달)
         */
        private String orderId;
        
        /**
         * 결제 금액
         */
        private Integer amount;
        
        /**
         * 구독 타입
         */
        private String subscriptionType;
        
        /**
         * 주문명
         */
        private String orderName;
        
        /**
         * 고객명
         */
        private String customerName;
    }
    
    // ========================================
    // 결제 승인 DTO
    // ========================================
    
    /**
     * 결제 승인 요청 DTO
     * 프론트엔드 → 백엔드 (/api/payment/confirm)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentConfirmRequest {
        /**
         * Toss Payments 결제 키
         */
        private String paymentKey;
        
        /**
         * 주문 ID
         */
        private String orderId;
        
        /**
         * 결제 금액 (위변조 검증용)
         */
        private Integer amount;
    }
    
    /**
     * 결제 승인 응답 DTO
     * 백엔드 → 프론트엔드
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentConfirmResponse {
        /**
         * 성공 여부
         */
        private Boolean success;
        
        /**
         * 주문 ID
         */
        private String orderId;
        
        /**
         * 결제 키
         */
        private String paymentKey;
        
        /**
         * 결제 금액
         */
        private Integer amount;
        
        /**
         * 결제 상태
         */
        private String status;
        
        /**
         * 승인 시간
         */
        private String approvedAt;
        
        /**
         * 결제 방법
         */
        private String method;
        
        /**
         * 구독 타입
         */
        private String subscriptionType;
        
        /**
         * 에러 메시지 (실패 시)
         */
        private String error;
    }
    
    // ========================================
    // 결제 취소 DTO
    // ========================================
    
    /**
     * 결제 취소 요청 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentCancelRequest {
        /**
         * 결제 키
         */
        private String paymentKey;
        
        /**
         * 취소 사유
         */
        private String cancelReason;
        
        /**
         * 부분 취소 금액 (선택)
         */
        private Integer cancelAmount;
        
        /**
         * 환불 계좌 (선택)
         */
        private RefundReceiveAccount refundReceiveAccount;
    }
    
    /**
     * 환불 계좌 정보
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefundReceiveAccount {
        /**
         * 은행 코드
         */
        private String bank;
        
        /**
         * 계좌 번호
         */
        private String accountNumber;
        
        /**
         * 예금주
         */
        private String holderName;
    }
    
    /**
     * 결제 취소 응답 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentCancelResponse {
        /**
         * 성공 여부
         */
        private Boolean success;
        
        /**
         * 메시지
         */
        private String message;
        
        /**
         * 주문 ID
         */
        private String orderId;
        
        /**
         * 취소 금액
         */
        private Integer canceledAmount;
        
        /**
         * 취소 시간
         */
        private String canceledAt;
    }
    
    // ========================================
    // 결제 내역 조회 DTO
    // ========================================
    
    /**
     * 결제 상세 정보 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentDetailResponse {
        /**
         * 결제 ID
         */
        private Long id;
        
        /**
         * 주문 ID
         */
        private String orderId;
        
        /**
         * 결제 키
         */
        private String paymentKey;
        
        /**
         * 결제 금액
         */
        private Integer amount;
        
        /**
         * 결제 상태
         */
        private String status;
        
        /**
         * 결제 방법
         */
        private String method;
        
        /**
         * 구독 타입
         */
        private String subscriptionType;
        
        /**
         * 생성 시간
         */
        private LocalDateTime createdAt;
        
        /**
         * 승인 시간
         */
        private LocalDateTime approvedAt;
        
        /**
         * 취소 시간
         */
        private LocalDateTime canceledAt;
        
        /**
         * 실패 사유
         */
        private String failReason;
    }
    
    /**
     * 결제 내역 목록 응답 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentHistoryResponse {
        /**
         * 총 결제 건수
         */
        private Integer totalCount;
        
        /**
         * 총 결제 금액
         */
        private Long totalAmount;
        
        /**
         * 결제 내역 목록
         */
        private List<PaymentDetailResponse> payments;
    }
    
    // ========================================
    // Toss Payments API 응답 DTO
    // ========================================
    
    /**
     * Toss Payments 결제 승인 응답
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TossPaymentResponse {
        /**
         * 결제 키
         */
        private String paymentKey;
        
        /**
         * 주문 ID
         */
        private String orderId;
        
        /**
         * 주문명
         */
        private String orderName;
        
        /**
         * 결제 상태
         */
        private String status;
        
        /**
         * 요청 시간
         */
        private String requestedAt;
        
        /**
         * 승인 시간
         */
        private String approvedAt;
        
        /**
         * 총 결제 금액
         */
        private Integer totalAmount;
        
        /**
         * 잔액
         */
        private Integer balanceAmount;
        
        /**
         * 공급가액
         */
        private Integer suppliedAmount;
        
        /**
         * 부가세
         */
        private Integer vat;
        
        /**
         * 결제 방법
         */
        private String method;
        
        /**
         * 카드 정보
         */
        private Card card;
        
        /**
         * 가상계좌 정보
         */
        private VirtualAccount virtualAccount;
        
        /**
         * 계좌이체 정보
         */
        private Transfer transfer;
        
        /**
         * 휴대폰 결제 정보
         */
        private MobilePhone mobilePhone;
        
        /**
         * 상품권 결제 정보
         */
        private GiftCertificate giftCertificate;
        
        /**
         * 실패 정보
         */
        private Failure failure;
        
        /**
         * 취소 내역
         */
        private List<Cancellation> cancels;
        
        /**
         * 카드 결제 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Card {
            /**
             * 카드사 코드
             */
            private String company;
            
            /**
             * 카드 번호 (마스킹)
             */
            private String number;
            
            /**
             * 할부 개월 수
             */
            private Integer installmentPlanMonths;
            
            /**
             * 카드사 승인 번호
             */
            private String approveNo;
            
            /**
             * 카드 타입 (신용/체크/기프트)
             */
            private String cardType;
            
            /**
             * 카드 소유자 타입 (개인/법인)
             */
            private String ownerType;
            
            /**
             * 매입사 코드
             */
            private String acquirerCode;
            
            /**
             * 영수증 URL
             */
            private String receiptUrl;
            
            /**
             * 무이자 할부 여부
             */
            private Boolean isInterestFree;
            
            /**
             * 카드 포인트 사용 여부
             */
            private String interestPayer;
        }
        
        /**
         * 가상계좌 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class VirtualAccount {
            /**
             * 가상계좌 번호
             */
            private String accountNumber;
            
            /**
             * 은행 코드
             */
            private String bankCode;
            
            /**
             * 입금자명
             */
            private String customerName;
            
            /**
             * 입금 기한
             */
            private String dueDate;
            
            /**
             * 계좌 타입
             */
            private String accountType;
            
            /**
             * 환불 상태
             */
            private String refundStatus;
            
            /**
             * 만료 여부
             */
            private Boolean expired;
            
            /**
             * 정산 상태
             */
            private String settlementStatus;
        }
        
        /**
         * 계좌이체 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Transfer {
            /**
             * 은행 코드
             */
            private String bankCode;
            
            /**
             * 정산 상태
             */
            private String settlementStatus;
        }
        
        /**
         * 휴대폰 결제 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class MobilePhone {
            /**
             * 고객 휴대폰 번호
             */
            private String customerMobilePhone;
            
            /**
             * 정산 상태
             */
            private String settlementStatus;
            
            /**
             * 영수증 URL
             */
            private String receiptUrl;
        }
        
        /**
         * 상품권 결제 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class GiftCertificate {
            /**
             * 승인 번호
             */
            private String approveNo;
            
            /**
             * 정산 상태
             */
            private String settlementStatus;
        }
        
        /**
         * 실패 정보
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Failure {
            /**
             * 에러 코드
             */
            private String code;
            
            /**
             * 에러 메시지
             */
            private String message;
        }
        
        /**
         * 취소 내역
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Cancellation {
            /**
             * 취소 금액
             */
            private Integer cancelAmount;
            
            /**
             * 취소 사유
             */
            private String cancelReason;
            
            /**
             * 취소 시간
             */
            private String canceledAt;
            
            /**
             * 취소 완료 시간
             */
            private String transactionKey;
            
            /**
             * 환불 처리 상태
             */
            private String refundableAmount;
        }
    }
    
    // ========================================
    // 통계 DTO
    // ========================================
    
    /**
     * 결제 통계 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentStatistics {
        /**
         * 총 결제 건수
         */
        private Long totalCount;
        
        /**
         * 총 결제 금액
         */
        private Long totalAmount;
        
        /**
         * 성공 건수
         */
        private Long successCount;
        
        /**
         * 실패 건수
         */
        private Long failedCount;
        
        /**
         * 취소 건수
         */
        private Long canceledCount;
        
        /**
         * 오늘 결제 건수
         */
        private Long todayCount;
        
        /**
         * 오늘 결제 금액
         */
        private Long todayAmount;
        
        /**
         * 이번 달 결제 건수
         */
        private Long monthlyCount;
        
        /**
         * 이번 달 결제 금액
         */
        private Long monthlyAmount;
    }
    
    /**
     * 구독 타입별 통계 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionTypeStats {
        /**
         * 구독 타입
         */
        private String subscriptionType;
        
        /**
         * 결제 건수
         */
        private Long count;
        
        /**
         * 총 금액
         */
        private Long totalAmount;
    }
    
    /**
     * 결제 방법별 통계 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentMethodStats {
        /**
         * 결제 방법 (카드, 계좌이체, 가상계좌 등)
         */
        private String method;
        
        /**
         * 결제 건수
         */
        private Long count;
        
        /**
         * 총 금액
         */
        private Long totalAmount;
    }
    
    // ========================================
    // 에러 응답 DTO
    // ========================================
    
    /**
     * 에러 응답 DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorResponse {
        /**
         * 성공 여부 (항상 false)
         */
        private Boolean success;
        
        /**
         * 에러 코드
         */
        private String code;
        
        /**
         * 에러 메시지
         */
        private String message;
        
        /**
         * 상세 정보
         */
        private String details;
    }
}