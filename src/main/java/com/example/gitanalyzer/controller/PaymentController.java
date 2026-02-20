package com.example.gitanalyzer.controller;

import com.example.gitanalyzer.dto.PaymentDto;
import com.example.gitanalyzer.entity.Payment;
import com.example.gitanalyzer.service.KakaoPayService;
import com.example.gitanalyzer.service.PaymentStatisticsService;
import com.example.gitanalyzer.service.TossPayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 통합 결제 API 컨트롤러
 * - 카카오페이
 * - 토스페이
 */
@Slf4j
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {
    
    private final KakaoPayService kakaoPayService;
    private final TossPayService tossPayService;
    private final PaymentStatisticsService statisticsService;
    
    // ========================================
    // 카카오페이 API
    // ========================================
    
    /**
     * 카카오페이 결제 준비
     * POST /api/payment/kakao/prepare
     */
    @PostMapping("/kakao/prepare")
    public Mono<ResponseEntity<?>> prepareKakaoPay(
            @RequestBody PaymentDto.PaymentRequest request,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return Mono.just(ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized")));
        }
        
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        
        return kakaoPayService.preparePayment(
                        githubId,
                        request.getSubscriptionType(),
                        request.getAmount())
                .<ResponseEntity<?>>map(response -> ResponseEntity.ok(Map.of(
                        "success", true,
                        "paymentUrl", response.getNext_redirect_pc_url(),
                        "tid", response.getTid()
                )))
                .onErrorResume(error -> {
                    log.error("KakaoPay prepare failed", error);
                    return Mono.just(ResponseEntity.badRequest()
                            .body(Map.of("success", false, "error", error.getMessage())));
                });
    }
    
    /**
     * 카카오페이 결제 승인 (리다이렉트 콜백)
     * GET /api/payment/kakao/success?pg_token=xxx&orderId=xxx
     */
    @GetMapping("/kakao/success")
    public Mono<RedirectView> kakaoPaySuccess(
            @RequestParam String pg_token,
            @RequestParam(required = false) String orderId) {
        
        log.info("✅ KakaoPay success callback: pg_token={}, orderId={}", pg_token, orderId);
        
        if (orderId == null || orderId.isEmpty()) {
            log.error("❌ orderId is null! Redirecting to fail page");
            return Mono.just(new RedirectView("/payment-fail.html?method=kakao&code=MISSING_ORDER_ID&message=OrderID가 없습니다"));
        }
        
        return kakaoPayService.approvePayment(pg_token, orderId)
                .map(response -> {
                    log.info("✅ KakaoPay approved successfully: aid={}", response.getAid());
                    return new RedirectView("/payment-success.html?method=kakao&orderId=" + orderId);
                })
                .onErrorResume(error -> {
                    log.error("❌ KakaoPay approval failed: {}", error.getMessage(), error);
                    return Mono.just(new RedirectView("/payment-fail.html?method=kakao&code=APPROVAL_FAILED&message=" + error.getMessage()));
                });
    }
    
    /**
     * 카카오페이 결제 취소
     * GET /api/payment/kakao/cancel
     */
    @GetMapping("/kakao/cancel")
    public RedirectView kakaoPayCancel() {
        log.info("KakaoPay canceled by user");
        return new RedirectView("/payment-fail.html?method=kakao&code=USER_CANCEL");
    }
    
    /**
     * 카카오페이 결제 실패
     * GET /api/payment/kakao/fail
     */
    @GetMapping("/kakao/fail")
    public RedirectView kakaoPayFail() {
        log.error("KakaoPay payment failed");
        return new RedirectView("/payment-fail.html?method=kakao&code=PAYMENT_FAILED");
    }
    
    // ========================================
    // 토스페이 API
    // ========================================
    
    /**
     * 토스페이 결제 준비
     * POST /api/payment/toss/prepare
     */
    @PostMapping("/toss/prepare")
    public Mono<ResponseEntity<?>> prepareTossPay(
            @RequestBody PaymentDto.PaymentRequest request,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return Mono.just(ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized")));
        }
        
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        
        return tossPayService.preparePayment(
                        githubId,
                        request.getSubscriptionType(),
                        request.getAmount())
                .<ResponseEntity<?>>map(response -> ResponseEntity.ok(Map.of(
                        "success", true,
                        "paymentUrl", response.getCheckoutPage(),
                        "payToken", response.getPayToken()
                )))
                .onErrorResume(error -> {
                    log.error("TossPay prepare failed", error);
                    return Mono.just(ResponseEntity.badRequest()
                            .body(Map.of("success", false, "error", error.getMessage())));
                });
    }
    
    /**
     * 토스페이 결제 승인 (리다이렉트 콜백)
     * GET /api/payment/toss/success?payToken=xxx
     */
    @GetMapping("/toss/success")
    public RedirectView tossPaySuccess(
            @RequestParam String payToken,
            @RequestParam(required = false) String orderId) {
        
        log.info("TossPay success callback: payToken={}, orderId={}", payToken, orderId);
        
        tossPayService.approvePayment(payToken, orderId)
                .subscribe(
                        response -> log.info("TossPay approved: {}", response.getPayToken()),
                        error -> log.error("TossPay approval failed", error)
                );
        
        return new RedirectView("/payment-success.html?method=toss");
    }
    
    /**
     * 토스페이 결제 콜백 (서버 간 통신)
     * POST /api/payment/toss/callback
     */
    @PostMapping("/toss/callback")
    public ResponseEntity<?> tossPayCallback(@RequestBody Map<String, Object> payload) {
        log.info("TossPay callback received: {}", payload);
        
        String payToken = (String) payload.get("payToken");
        String status = (String) payload.get("status");
        
        if ("PAY_COMPLETE".equals(status)) {
            log.info("TossPay payment completed: {}", payToken);
        }
        
        return ResponseEntity.ok(Map.of("success", true));
    }
    
    // ========================================
    // 통계 및 내역 조회 API
    // ========================================
    
    /**
     * 사용자 결제 내역 조회
     * GET /api/payment/history?page=0&size=10
     */
    @GetMapping("/history")
    public ResponseEntity<?> getPaymentHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized"));
        }
        
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            PaymentDto.PaymentHistoryResponse history = 
                    statisticsService.getUserPaymentHistory(githubId, pageable);
            
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            log.error("Failed to get payment history", e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * 사용자 결제 통계
     * GET /api/payment/statistics/user
     */
    @GetMapping("/statistics/user")
    public ResponseEntity<?> getUserStatistics(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized"));
        }
        
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        
        try {
            PaymentDto.PaymentStatistics stats = 
                    statisticsService.getUserStatistics(githubId);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Failed to get user statistics", e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * 전체 결제 통계 (관리자용)
     * GET /api/payment/statistics/overall
     */
    @GetMapping("/statistics/overall")
    public ResponseEntity<?> getOverallStatistics(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Unauthorized"));
        }
        
        try {
            PaymentDto.PaymentStatistics stats = 
                    statisticsService.getOverallStatistics();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Failed to get overall statistics", e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}