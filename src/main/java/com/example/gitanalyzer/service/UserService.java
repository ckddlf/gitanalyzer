package com.example.gitanalyzer.service;

import com.example.gitanalyzer.entity.User;
import com.example.gitanalyzer.entity.User.SubscriptionType;
import com.example.gitanalyzer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 사용자 관리 서비스 (Database 기반)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository userRepository;
    
    /**
     * 사용자 조회 또는 생성
     */
    @Transactional
    public User getOrCreateUser(String githubId, String username) {
        return userRepository.findByGithubId(githubId)
                .orElseGet(() -> {
                    log.info("Creating new user: githubId={}, username={}", githubId, username);
                    User newUser = User.builder()
                            .githubId(githubId)
                            .username(username)
                            .subscriptionType(SubscriptionType.FREE)
                            .todayUsageCount(0)
                            .createdAt(LocalDateTime.now())
                            .build();
                    return userRepository.save(newUser);
                });
    }
    
    /**
     * 사용자 조회
     */
    public User getUser(String githubId) {
        return userRepository.findByGithubId(githubId)
                .orElse(null);
    }
    
    /**
     * 사용 가능 여부 확인
     */
    public boolean canUseService(String githubId) {
        User user = getUser(githubId);
        if (user == null) {
            return false;
        }
        return user.canUseService();
    }
    
    /**
     * 서비스 사용 기록
     */
    @Transactional
    public void recordUsage(String githubId) {
        User user = getUser(githubId);
        if (user != null) {
            user.incrementUsage();
            userRepository.save(user);
            log.info("Usage recorded for user: {}, type: {}, count: {}", 
                githubId, user.getSubscriptionType(), user.getTodayUsageCount());
        }
    }
    
    /**
     * 24시간 구독 활성화
     */
    @Transactional
    public void activateDailySubscription(String githubId) {
        User user = getUser(githubId);
        if (user != null) {
            user.activateDailySubscription();
            userRepository.save(user);
            log.info("24-hour subscription activated for user: {}", githubId);
        }
    }
    
    /**
     * 월 구독 활성화
     */
    @Transactional
    public void activateMonthlySubscription(String githubId) {
        User user = getUser(githubId);
        if (user != null) {
            user.activateMonthlySubscription();
            userRepository.save(user);
            log.info("Monthly subscription activated for user: {}", githubId);
        }
    }
    
    /**
     * 무료 플랜으로 변경
     */
    @Transactional
    public void downgradeToFree(String githubId) {
        User user = getUser(githubId);
        if (user != null) {
            user.setSubscriptionType(SubscriptionType.FREE);
            user.setDailySubscriptionStart(null);
            userRepository.save(user);
            log.info("User downgraded to FREE: {}", githubId);
        }
    }
    
    /**
     * 사용자 정보 업데이트
     */
    @Transactional
    public void updateUser(User user) {
        userRepository.save(user);
    }
}