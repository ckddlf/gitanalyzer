package com.example.gitanalyzer.controller;

import com.example.gitanalyzer.dto.AnalysisRequestDto;
import com.example.gitanalyzer.dto.AnalysisResponseDto;
import com.example.gitanalyzer.entity.User;
import com.example.gitanalyzer.service.AnalysisService;
import com.example.gitanalyzer.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;
    private final UserService userService;

    /**
     * 프로젝트 분석 API (사용 제한 적용)
     */
    @PostMapping("/analyze")
    public Mono<ResponseEntity<?>> analyzeRepository(
            @RequestBody AnalysisRequestDto request,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized")));
        }

        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        String username = oauth2User.getAttribute("login");
        
        log.info("Analysis request from user: {} ({}), URL: {}", username, githubId, request.getRepositoryUrl());
        
        // 사용자 조회 또는 생성
        User user = userService.getOrCreateUser(githubId, username);
        
        // 사용 가능 여부 확인
        if (!user.canUseService()) {
            String message = getUsageLimitMessage(user);
            log.warn("Usage limit exceeded for user: {} ({}), type: {}", 
                username, githubId, user.getSubscriptionType());
            
            return Mono.just(ResponseEntity.status(429)
                    .body(Map.of(
                        "error", "Usage limit exceeded",
                        "message", message,
                        "subscriptionType", user.getSubscriptionType().toString(),
                        "todayUsageCount", user.getTodayUsageCount() != null ? user.getTodayUsageCount() : 0,
                        "remainingHours", user.getRemainingHours() != null ? user.getRemainingHours() : 0
                    )));
        }

        return analysisService.analyzeRepository(request, authentication)
                .doOnSuccess(response -> {
                    // 사용 기록
                    userService.recordUsage(githubId);
                    log.info("Analysis completed for user: {} ({}), usage count: {}", 
                        username, githubId, user.getTodayUsageCount());
                })
                .<ResponseEntity<?>>map(response -> ResponseEntity.ok(response))  // ← 타입 파라미터 명시
                .onErrorResume(IllegalArgumentException.class, e -> {
                    log.error("Invalid request: {}", e.getMessage());
                    return Mono.just(ResponseEntity.badRequest()
                            .body(Map.of("error", e.getMessage())));
                })
                .onErrorResume(IllegalStateException.class, e -> {
                    log.error("Authentication error: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("error", e.getMessage())));
                })
                .onErrorResume(Exception.class, e -> {
                    log.error("Unexpected error during analysis", e);
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Internal server error")));
                });
    }

    /**
     * 사용 제한 메시지 생성
     */
    private String getUsageLimitMessage(User user) {
        switch (user.getSubscriptionType()) {
            case FREE:
                return "무료 플랜은 하루 1회만 사용 가능합니다. 24시간 패스 또는 월 구독을 이용하세요.";
            case DAILY:
                Long remainingHours = user.getRemainingHours();
                if (remainingHours != null && remainingHours <= 0) {
                    return "24시간 패스가 만료되었습니다. 다시 구독하시겠습니까?";
                }
                return String.format("24시간 패스가 만료되었습니다. (남은 시간: %d시간)", remainingHours);
            default:
                return "서비스를 사용할 수 없습니다.";
        }
    }

    /**
     * Health Check API
     */
    @GetMapping("/public/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "service", "GitAnalyzer Backend"
        ));
    }
}