package com.example.gitanalyzer.service;

import com.example.gitanalyzer.entity.Payment;
import com.example.gitanalyzer.entity.User;
import com.example.gitanalyzer.repository.PaymentRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 카카오페이 공식 API 연동
 * 문서: https://developers.kakaopay.com/docs/payment/online/single-payment
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KakaoPayService {
    
    private final PaymentRepository paymentRepository;
    private final UserService userService;
    private final WebClient.Builder webClientBuilder;
    
    @Value("${kakaopay.secret-key}")
    private String secretKey;
    
    @Value("${kakaopay.cid:TC0ONETIME}")
    private String cid;
    
    // 카카오페이 공식 API URL
    private static final String KAKAO_PAY_API_URL = "https://open-api.kakaopay.com";
    
    /**
     * 결제 준비 (Payment Ready)
     * https://developers.kakaopay.com/docs/payment/online/single-payment#payment-ready-request
     */
    @Transactional
    public Mono<KakaoPayReadyResponse> preparePayment(
            String githubId, String subscriptionType, Integer amount) {
        
        String orderId = generateOrderId();
        String itemName = subscriptionType.equals("DAILY") ? "24시간 패스" : "월 구독";
        
        // DB에 결제 정보 저장
        User.SubscriptionType subType = User.SubscriptionType.valueOf(subscriptionType);
        Payment payment = Payment.builder()
                .orderId(orderId)
                .githubId(githubId)
                .amount(amount)
                .status(Payment.PaymentStatus.PENDING)
                .subscriptionType(subType)
                .method("KAKAO_PAY")
                .build();
        
        paymentRepository.save(payment);
        log.info("💾 결제 정보 저장: orderId={}, githubId={}, amount={}", 
                orderId, githubId, amount);
        // API 요청 바디 (JSON)
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("cid", cid);
        requestBody.put("partner_order_id", orderId);
        requestBody.put("partner_user_id", githubId);
        requestBody.put("item_name", itemName);
        requestBody.put("quantity", 1);
        requestBody.put("total_amount", amount);
        requestBody.put("tax_free_amount", 0);
        requestBody.put("approval_url", "http://localhost:8080/api/payment/kakao/success?orderId=" + orderId);
        requestBody.put("cancel_url", "http://localhost:8080/api/payment/kakao/cancel");
        requestBody.put("fail_url", "http://localhost:8080/api/payment/kakao/fail");
        
        String url = KAKAO_PAY_API_URL + "/online/v1/payment/ready";
        
        log.info("🔵 카카오페이 결제 준비: orderId={}, cid={}, amount={}", orderId, cid, amount);
        log.debug("Request URL: {}", url);
        log.debug("Authorization: SECRET {}", secretKey.substring(0, 10) + "...");
        
        return webClientBuilder.build()
                .post()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "SECRET_KEY " + secretKey)  // ← SECRET 키워드 필수!
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(KakaoPayReadyResponse.class)
                .doOnSuccess(response -> {
                    payment.setPaymentKey(response.getTid());
                    paymentRepository.save(payment);
                    log.info("✅ 카카오페이 준비 완료: tid={}", response.getTid());
                })
                .doOnError(error -> {
                    log.error("❌ 카카오페이 준비 실패: {}", error.getMessage(), error);
                    payment.setStatus(Payment.PaymentStatus.FAILED);
                    payment.setFailReason(error.getMessage());
                    paymentRepository.save(payment);
                });
    }
    
    /**
     * 결제 승인 (Payment Approve)
     * https://developers.kakaopay.com/docs/payment/online/single-payment#payment-approve-request
     */
    @Transactional
    public Mono<KakaoPayApproveResponse> approvePayment(String pgToken, String orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다."));
        
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("cid", cid);
        requestBody.put("tid", payment.getPaymentKey());
        requestBody.put("partner_order_id", orderId);
        requestBody.put("partner_user_id", payment.getGithubId());
        requestBody.put("pg_token", pgToken);
        
        String url = KAKAO_PAY_API_URL + "/online/v1/payment/approve";
        
        log.info("🔵 카카오페이 승인 요청: orderId={}, tid={}", orderId, payment.getPaymentKey());
        
        return webClientBuilder.build()
                .post()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "SECRET_KEY " + secretKey)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(KakaoPayApproveResponse.class)
                .doOnSuccess(response -> {
                    handlePaymentSuccess(payment, response);
                })
                .doOnError(error -> {
                    handlePaymentFailure(payment, error.getMessage());
                });
    }
    
    /**
     * 결제 성공 처리
     */
    @Transactional
    protected void handlePaymentSuccess(Payment payment, KakaoPayApproveResponse response) {
        payment.setStatus(Payment.PaymentStatus.DONE);
        payment.setApprovedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        
        // 구독 활성화
        if (payment.getSubscriptionType() == User.SubscriptionType.DAILY) {
            userService.activateDailySubscription(payment.getGithubId());
        } else if (payment.getSubscriptionType() == User.SubscriptionType.MONTHLY) {
            userService.activateMonthlySubscription(payment.getGithubId());
        }
        
        log.info("✅ 카카오페이 승인 완료: orderId={}, aid={}", 
                payment.getOrderId(), response.getAid());
    }
    
    /**
     * 결제 실패 처리
     */
    @Transactional
    protected void handlePaymentFailure(Payment payment, String reason) {
        payment.setStatus(Payment.PaymentStatus.FAILED);
        payment.setFailReason(reason);
        paymentRepository.save(payment);
        
        log.error("❌ 카카오페이 실패: orderId={}, reason={}", payment.getOrderId(), reason);
    }
    
    /**
     * 주문 ID 생성
     */
    private String generateOrderId() {
        return "KP_" + System.currentTimeMillis() + "_" + 
               UUID.randomUUID().toString().substring(0, 8);
    }
    
    // ==================== DTO Classes ====================
    
    /**
     * 결제 준비 응답
     */
    @Data
    public static class KakaoPayReadyResponse {
        private String tid;                      // 결제 고유번호
        private String next_redirect_app_url;    // 앱 결제 URL
        private String next_redirect_mobile_url; // 모바일 웹 결제 URL
        private String next_redirect_pc_url;     // PC 웹 결제 URL
        private String android_app_scheme;
        private String ios_app_scheme;
        private String created_at;
    }
    
    /**
     * 결제 승인 응답
     */
    @Data
    public static class KakaoPayApproveResponse {
        private String aid;                  // 요청 고유번호
        private String tid;                  // 결제 고유번호
        private String cid;                  // 가맹점 코드
        private String sid;                  // 정기결제 ID
        private String partner_order_id;     // 주문번호
        private String partner_user_id;      // 사용자 ID
        private String payment_method_type;  // 결제 수단
        private AmountInfo amount;           // 결제 금액
        private CardInfo card_info;          // 카드 정보
        private String item_name;            // 상품명
        private String item_code;
        private Integer quantity;
        private String created_at;
        private String approved_at;
        private String payload;
        
        @Data
        public static class AmountInfo {
            private Integer total;
            private Integer tax_free;
            private Integer vat;
            private Integer point;
            private Integer discount;
            private Integer green_deposit;
        }
        
        @Data
        public static class CardInfo {
            private String kakaopay_purchase_corp;
            private String kakaopay_purchase_corp_code;
            private String kakaopay_issuer_corp;
            private String kakaopay_issuer_corp_code;
            private String bin;
            private String card_type;
            private String install_month;
            private String approved_id;
            private String card_mid;
            private String interest_free_install;
            private String installment_type;
            private String card_item_code;
        }
    }
}