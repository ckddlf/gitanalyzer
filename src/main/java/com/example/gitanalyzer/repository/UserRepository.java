package com.example.gitanalyzer.repository;

import com.example.gitanalyzer.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * GitHub ID로 사용자 조회
     */
    Optional<User> findByGithubId(String githubId);
    
    /**
     * GitHub ID 존재 여부 확인
     */
    boolean existsByGithubId(String githubId);
    
    /**
     * Username으로 사용자 조회
     */
    Optional<User> findByUsername(String username);
}




















