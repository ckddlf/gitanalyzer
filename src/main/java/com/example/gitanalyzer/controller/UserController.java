package com.example.gitanalyzer.controller;

import com.example.gitanalyzer.entity.User;
import com.example.gitanalyzer.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {
    
    private final UserService userService;
    
    /**
     * 현재 로그인한 사용자 정보 조회
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
        
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String githubId = oauth2User.getAttribute("id").toString();
        String username = oauth2User.getAttribute("login");
        
        // 사용자 조회 또는 생성
        User user = userService.getOrCreateUser(githubId, username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("authenticated", true);
        response.put("githubId", user.getGithubId());
        response.put("username", user.getUsername());
        response.put("subscriptionType", user.getSubscriptionType());
        response.put("canUseService", user.canUseService());
        response.put("todayUsageCount", user.getTodayUsageCount());
        
        if (user.getSubscriptionType() == User.SubscriptionType.DAILY) {
            response.put("remainingHours", user.getRemainingHours());
        }
        
        return ResponseEntity.ok(response);
    }
    
    // ========================================
    // 구독 활성화는 이제 결제 완료 후에만 가능
    // /api/payment/confirm에서 자동으로 처리됨
    // ========================================
}