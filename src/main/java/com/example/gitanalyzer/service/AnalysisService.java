package com.example.gitanalyzer.service;

import com.example.gitanalyzer.dto.AnalysisRequestDto;
import com.example.gitanalyzer.dto.AnalysisResponseDto;
import com.example.gitanalyzer.dto.github.GitHubRepositoryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final GitHubService githubService;
    private final ClaudeAIService claudeAIService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    /**
     * GitHub 레포지토리 분석 수행
     */
    public Mono<AnalysisResponseDto> analyzeRepository(
            AnalysisRequestDto request, 
            Authentication authentication) {
        
        log.info("Starting repository analysis for URL: {}", request.getRepositoryUrl());
        
        try {
            // GitHub OAuth 토큰 가져오기
            String accessToken = getGitHubAccessToken(authentication);
            
            // GitHub URL 파싱
            String[] repoInfo = githubService.parseGitHubUrl(request.getRepositoryUrl());
            String owner = repoInfo[0];
            String repo = repoInfo[1];
            
            // 1. GitHub 레포지토리 정보 수집
            return Mono.zip(
                githubService.getRepository(owner, repo, accessToken),
                githubService.getLanguages(owner, repo, accessToken),
                githubService.getReadme(owner, repo, accessToken),
                githubService.getAllSourceFiles(owner, repo, accessToken)  // 모든 소스 파일 가져오기
            )
            .flatMap(tuple -> {
                GitHubRepositoryDto repository = tuple.getT1();
                Map<String, Long> languages = tuple.getT2();
                String readme = tuple.getT3();
                Map<String, String> sourceFiles = tuple.getT4();  // 모든 소스 파일
                
                log.info("Successfully collected GitHub data for: {}", repository.getFullName());
                log.info("Total source files collected: {}", sourceFiles.size());
                
                // 2. AI 분석 수행
                return Mono.zip(
                    claudeAIService.generateResumeContent(repository, languages, readme, sourceFiles),
                    claudeAIService.generatePortfolioContent(repository, languages, readme, sourceFiles)
                )
                .map(aiTuple -> {
                    AnalysisResponseDto.ResumeContent resumeContent = aiTuple.getT1();
                    AnalysisResponseDto.PortfolioContent portfolioContent = aiTuple.getT2();
                    
                    // 3. 응답 DTO 생성
                    return AnalysisResponseDto.builder()
                            .repositoryInfo(buildRepositoryInfo(repository, languages))
                            .resumeContent(resumeContent)
                            .portfolioContent(portfolioContent)
                            .build();
                });
            })
            .doOnSuccess(response -> 
                log.info("Successfully completed analysis for: {}", request.getRepositoryUrl()))
            .doOnError(error -> 
                log.error("Error during analysis: {}", error.getMessage(), error));
            
        } catch (Exception e) {
            log.error("Error parsing GitHub URL: {}", e.getMessage());
            return Mono.error(new IllegalArgumentException("Invalid GitHub URL format"));
        }
    }

    /**
     * GitHub Access Token 가져오기
     */
    private String getGitHubAccessToken(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalStateException("User is not authenticated");
        }
        
        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
            "github", 
            authentication.getName()
        );
        
        if (client == null || client.getAccessToken() == null) {
            throw new IllegalStateException("GitHub access token not found");
        }
        
        return client.getAccessToken().getTokenValue();
    }

    /**
     * Repository 정보 DTO 생성
     */
    private AnalysisResponseDto.RepositoryInfo buildRepositoryInfo(
            GitHubRepositoryDto repository, 
            Map<String, Long> languages) {
        
        List<String> topics = repository.getTopics() != null 
            ? List.of(repository.getTopics()) 
            : List.of();
        
        return AnalysisResponseDto.RepositoryInfo.builder()
                .name(repository.getName())
                .fullName(repository.getFullName())
                .description(repository.getDescription())
                .url(repository.getHtmlUrl())
                .owner(repository.getOwner().getLogin())
                .languages(languages)
                .stars(repository.getStargazersCount())
                .forks(repository.getForksCount())
                .topics(topics)
                .build();
    }
}