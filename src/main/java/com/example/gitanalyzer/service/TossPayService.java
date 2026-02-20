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

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

/**
 * 토스페이 직접 연동 서비스
 * 수수료: 2.0% + VAT (가장 저렴!)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TossPayService {
    
    private final PaymentRepository paymentRepository;
    private final UserService userService;
    private final WebClient.Builder webClientBuilder;
    
    @Value("${tosspay.app-key}")
    private String appKey;
    
    @Value("${tosspay.secret-key}")
    private String secretKey;
    
    private static final String TOSS_PAY_API_URL = "https://pay.toss.im/api/v2";
    
    /**
     * 토스페이 결제 준비
     */
    @Transactional
    public Mono<TossPayReadyResponse> preparePayment(
            String githubId,
            String subscriptionType,
            Integer amount) {
        
        String orderId = generateOrderId();
        String orderNo = orderId.replace("TOSS_", "");
        String productDesc = subscriptionType.equals("DAILY") ? "24시간 패스" : "월 구독";
        
        // 결제 정보 DB 저장
        User.SubscriptionType subType = User.SubscriptionType.valueOf(subscriptionType);
        Payment payment = Payment.builder()
                .orderId(orderId)
                .githubId(githubId)
                .amount(amount)
                .status(Payment.PaymentStatus.PENDING)
                .subscriptionType(subType)
                .method("TOSS_PAY")
                .build();
        
        paymentRepository.save(payment);
        
        // 토스페이 결제 준비 API 호출
        String url = TOSS_PAY_API_URL + "/payments";
        
        TossPayReadyRequest request = new TossPayReadyRequest();
        request.setOrderNo(orderNo);
        request.setAmount(amount);
        request.setProductDesc(productDesc);
        request.setReturnUrl("http://localhost:8080/api/payment/toss/success");
        request.setResultCallback("http://localhost:8080/api/payment/toss/callback");
        request.setAutoExecute(true);
        
        return webClientBuilder.build()
                .post()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, getAuthorizationHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(TossPayReadyResponse.class)
                .doOnSuccess(response -> {
                    // 결제 번호 저장
                    payment.setPaymentKey(response.getPayToken());
                    paymentRepository.save(payment);
                    log.info("TossPay ready: orderId={}, payToken={}", 
                            orderId, response.getPayToken());
                });
    }
    
    /**
     * 토스페이 결제 승인 (콜백)
     */
    @Transactional
    public Mono<TossPayApproveResponse> approvePayment(String payToken, String orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다."));
        
        String url = TOSS_PAY_API_URL + "/payments/" + payToken;
        
        return webClientBuilder.build()
                .get()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, getAuthorizationHeader())
                .retrieve()
                .bodyToMono(TossPayApproveResponse.class)
                .doOnSuccess(response -> {
                    if ("PAY_COMPLETE".equals(response.getStatus())) {
                        handlePaymentSuccess(payment, response);
                    } else {
                        handlePaymentFailure(payment, "결제 상태 오류: " + response.getStatus());
                    }
                })
                .doOnError(error -> {
                    handlePaymentFailure(payment, error.getMessage());
                });
    }
    
    /**
     * 결제 성공 처리
     */
    @Transactional
    protected void handlePaymentSuccess(Payment payment, TossPayApproveResponse response) {
        payment.setStatus(Payment.PaymentStatus.DONE);
        payment.setApprovedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        
        // 구독 활성화
        if (payment.getSubscriptionType() == User.SubscriptionType.DAILY) {
            userService.activateDailySubscription(payment.getGithubId());
        } else if (payment.getSubscriptionType() == User.SubscriptionType.MONTHLY) {
            userService.activateMonthlySubscription(payment.getGithubId());
        }
        
        log.info("TossPay approved: orderId={}, payToken={}", 
                payment.getOrderId(), response.getPayToken());
    }
    
    /**
     * 결제 실패 처리
     */
    @Transactional
    protected void handlePaymentFailure(Payment payment, String reason) {
        payment.setStatus(Payment.PaymentStatus.FAILED);
        payment.setFailReason(reason);
        paymentRepository.save(payment);
        
        log.error("TossPay failed: orderId={}, reason={}", payment.getOrderId(), reason);
    }
    
    /**
     * Authorization 헤더 생성
     */
    private String getAuthorizationHeader() {
        String credentials = appKey + ":" + secretKey;
        String encoded = Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
    
    /**
     * 주문 ID 생성
     */
    private String generateOrderId() {
        return "TOSS_" + System.currentTimeMillis() + "_" + 
               UUID.randomUUID().toString().substring(0, 8);
    }
    
    // DTO Classes
    
    @Data
    public static class TossPayReadyRequest {
        private String orderNo;
        private Integer amount;
        private String productDesc;
        private String returnUrl;
        private String resultCallback;
        private Boolean autoExecute;
    }
    
    @Data
    public static class TossPayReadyResponse {
        private String code;
        private String payToken;
        private String checkoutPage;
    }
    
    @Data
    public static class TossPayApproveResponse {
        private String code;
        private String payToken;
        private String orderNo;
        private Integer amount;
        private String status;
        private String transactionId;
        private String paidAt;
    }
}