package com.example.gitanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.gitanalyzer.dto.AnalysisResponseDto;
import com.example.gitanalyzer.dto.github.GitHubRepositoryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaudeAIService {

    @Qualifier("anthropicWebClient")
    private final WebClient anthropicWebClient;

    @Value("${anthropic.api.model}")
    private String model;

    @Value("${anthropic.api.max-tokens}")
    private Integer maxTokens;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 이력서용 프로젝트 분석 생성
     */
    public Mono<AnalysisResponseDto.ResumeContent> generateResumeContent(
            GitHubRepositoryDto repository,
            Map<String, Long> languages,
            String readme,
            Map<String, String> sourceFiles) {
        
        log.info("Generating resume content for repository: {}", repository.getFullName());
        log.info("Source files received: {}", sourceFiles != null ? sourceFiles.size() : 0);
        
        // 소스 파일 상세 로그 (디버깅용)
        if (sourceFiles != null && !sourceFiles.isEmpty()) {
            log.info("===== SOURCE FILES COLLECTED =====");
            sourceFiles.forEach((path, content) -> {
                log.info("File: {} ({}chars)", path, content.length());
            });
            log.info("===== TOTAL: {} FILES =====", sourceFiles.size());
        }
        
        String prompt = buildResumePrompt(repository, languages, readme, sourceFiles);
        log.info("Resume prompt length: {} characters", prompt.length());
        
        // 프롬프트 미리보기 (처음 500자)
        log.info("===== PROMPT PREVIEW =====");
        log.info("{}", prompt.substring(0, Math.min(500, prompt.length())));
        log.info("... (총 {}자)", prompt.length());
        log.info("==========================");
        
        return callClaudeAPI(prompt)
                .map(this::parseResumeResponse)
                .doOnSuccess(content -> log.info("Successfully generated resume content"))
                .doOnError(error -> log.error("Failed to generate resume content", error));
    }

    /**
     * 포트폴리오용 상세 분석 생성
     */
    public Mono<AnalysisResponseDto.PortfolioContent> generatePortfolioContent(
            GitHubRepositoryDto repository,
            Map<String, Long> languages,
            String readme,
            Map<String, String> sourceFiles) {
        
        log.info("Generating portfolio content for repository: {}", repository.getFullName());
        log.info("Source files received: {}", sourceFiles != null ? sourceFiles.size() : 0);
        
        String prompt = buildPortfolioPrompt(repository, languages, readme, sourceFiles);
        log.info("Portfolio prompt length: {} characters", prompt.length());
        
        return callClaudeAPI(prompt)
                .map(this::parsePortfolioResponse)
                .doOnSuccess(content -> log.info("Successfully generated portfolio content"))
                .doOnError(error -> log.error("Failed to generate portfolio content", error));
    }

    /**
     * Claude API 호출
     */
    private Mono<String> callClaudeAPI(String prompt) {
        log.info("Calling Claude API with prompt length: {}", prompt.length());
        /* 
        // ===== 테스트용: Claude API 호출 스킵 =====
        log.warn("⚠️ TESTING MODE: Skipping Claude API call, returning mock data");
        log.info("Prompt that would be sent:");
        log.info("==================================================");
        log.info("{}", prompt);
        log.info("==================================================");
        
        // Mock 응답 반환
        String mockResponse = """
        {
          "model": "claude-sonnet-4-20250514",
          "id": "msg_test123",
          "type": "message",
          "role": "assistant",
          "content": [{
            "type": "text",
            "text": "{\\"overview\\":\\"테스트 프로젝트\\",\\"keyFeatures\\":[\\"기능1\\",\\"기능2\\"],\\"techStack\\":[\\"Java\\",\\"Spring\\"],\\"technicalHighlights\\":[\\"특징1\\"],\\"achievements\\":\\"성과\\"}"
          }]
        }
        """;
       
        return Mono.just(mockResponse);
         */
        // ===== 실제 API 호출 코드 (주석 처리됨) =====
        
        Map<String, Object> requestBody = Map.of(
            "model", model,
            "max_tokens", maxTokens,
            "messages", List.of(
                Map.of(
                    "role", "user",
                    "content", prompt
                )
            )
        );

        return anthropicWebClient.post()
                .uri("/v1/messages")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .doOnNext(response -> {
                    log.info("Received Claude API response, length: {}", response.length());
                    log.debug("Claude API response preview: {}", response.substring(0, Math.min(200, response.length())));
                })
                .map(response -> {
                    try {
                        JsonNode root = objectMapper.readTree(response);
                        JsonNode content = root.path("content");
                        if (content.isArray() && content.size() > 0) {
                            String textContent = content.get(0).path("text").asText();
                            log.info("Extracted text content length: {}", textContent.length());
                            return textContent;
                        }
                        log.warn("No text content found in Claude API response");
                        return "";
                    } catch (Exception e) {
                        log.error("Error parsing Claude API response", e);
                        return "";
                    }
                })
                .doOnError(error -> {
                    log.error("Error calling Claude API: {}", error.getMessage());
                    if (error instanceof org.springframework.web.reactive.function.client.WebClientResponseException) {
                        org.springframework.web.reactive.function.client.WebClientResponseException webError = 
                            (org.springframework.web.reactive.function.client.WebClientResponseException) error;
                        log.error("API Error Status: {}", webError.getStatusCode());
                        log.error("API Error Body: {}", webError.getResponseBodyAsString());
                    }
                });
        
    }

    /**
     * 이력서용 프롬프트 생성
     */
    private String buildResumePrompt(GitHubRepositoryDto repository, Map<String, Long> languages, 
                                     String readme, Map<String, String> sourceFiles) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("당신은 개발자의 이력서 작성을 돕는 전문가입니다.\n\n");
        prompt.append("다음 GitHub 프로젝트 정보를 분석하여 이력서에 들어갈 프로젝트 소개를 작성해주세요.\n\n");
        
        prompt.append("# 프로젝트 기본 정보\n");
        prompt.append(String.format("- 프로젝트명: %s\n", repository.getName()));
        prompt.append(String.format("- 설명: %s\n", repository.getDescription()));
        prompt.append(String.format("- GitHub 스타: %d\n", repository.getStargazersCount()));
        prompt.append(String.format("- 포크: %d\n\n", repository.getForksCount()));
        
        prompt.append("# 사용된 언어\n");
        languages.forEach((lang, bytes) -> 
            prompt.append(String.format("- %s\n", lang))
        );
        prompt.append("\n");
        
        if (readme != null && !readme.isEmpty()) {
            prompt.append("# README 내용\n");
            prompt.append(readme.substring(0, Math.min(readme.length(), 3000)));
            prompt.append("\n\n");
        }
        
        // 소스 파일 분석 추가
        if (sourceFiles != null && !sourceFiles.isEmpty()) {
            prompt.append("# 프로젝트 구조 및 주요 파일\n");
            prompt.append(String.format("총 %d개의 소스 파일이 있습니다.\n\n", sourceFiles.size()));
            
            // 주요 파일들만 포함 (토큰 제한 고려)
            appendImportantSourceFiles(prompt, sourceFiles, 10000);
        }
        
        prompt.append("\n다음 형식으로 JSON 응답을 작성해주세요:\n");
        prompt.append("{\n");
        prompt.append("  \"overview\": \"프로젝트 개요 (2-3문장)\",\n");
        prompt.append("  \"keyFeatures\": [\"핵심 기능 1\", \"핵심 기능 2\", \"핵심 기능 3\"],\n");
        prompt.append("  \"techStack\": [\"기술 1\", \"기술 2\", \"기술 3\"],\n");
        prompt.append("  \"technicalHighlights\": [\"기술적 특징 1\", \"기술적 특징 2\"],\n");
        prompt.append("  \"achievements\": \"프로젝트 성과 (1-2문장)\"\n");
        prompt.append("}\n\n");
        prompt.append("반드시 위 JSON 형식으로만 응답하고, 다른 설명은 포함하지 마세요.");
        
        return prompt.toString();
    }

    /**
     * 포트폴리오용 프롬프트 생성
     */
    private String buildPortfolioPrompt(GitHubRepositoryDto repository, Map<String, Long> languages,
                                       String readme, Map<String, String> sourceFiles) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("당신은 개발자의 포트폴리오 작성을 돕는 전문가입니다.\n\n");
        prompt.append("다음 GitHub 프로젝트 정보를 분석하여 포트폴리오에 들어갈 상세한 프로젝트 설명을 작성해주세요.\n\n");
        
        prompt.append("# 프로젝트 기본 정보\n");
        prompt.append(String.format("- 프로젝트명: %s\n", repository.getName()));
        prompt.append(String.format("- 설명: %s\n", repository.getDescription()));
        prompt.append(String.format("- GitHub 스타: %d\n", repository.getStargazersCount()));
        prompt.append(String.format("- 포크: %d\n\n", repository.getForksCount()));
        
        prompt.append("# 사용된 언어\n");
        languages.forEach((lang, bytes) -> 
            prompt.append(String.format("- %s\n", lang))
        );
        prompt.append("\n");
        
        if (readme != null && !readme.isEmpty()) {
            prompt.append("# README 내용\n");
            prompt.append(readme.substring(0, Math.min(readme.length(), 5000)));
            prompt.append("\n\n");
        }
        
        // 소스 파일 상세 분석
        if (sourceFiles != null && !sourceFiles.isEmpty()) {
            prompt.append("# 프로젝트 구조 및 소스 코드 분석\n");
            prompt.append(String.format("총 %d개의 소스 파일이 있습니다.\n\n", sourceFiles.size()));
            
            // 포트폴리오는 더 상세하게 (더 많은 파일 포함)
            appendImportantSourceFiles(prompt, sourceFiles, 20000);
        }
        
        prompt.append("\n다음 형식으로 JSON 응답을 작성해주세요:\n");
        prompt.append("{\n");
        prompt.append("  \"background\": \"프로젝트 배경 및 목적 (3-4문장)\",\n");
        prompt.append("  \"functionalRequirements\": [\"기능 요구사항 1\", \"기능 요구사항 2\", \"기능 요구사항 3\"],\n");
        prompt.append("  \"coreImplementations\": [\"핵심 구현사항 1\", \"핵심 구현사항 2\", \"핵심 구현사항 3\"],\n");
        prompt.append("  \"technicalChallenges\": [\"기술적 도전과제 1\", \"기술적 도전과제 2\"],\n");
        prompt.append("  \"problemSolving\": [\"문제 해결 과정 1\", \"문제 해결 과정 2\"],\n");
        prompt.append("  \"testingAndQuality\": \"테스트 및 품질 관리 방법 (2-3문장)\",\n");
        prompt.append("  \"futureImprovements\": \"향후 개선 계획 (2-3문장)\"\n");
        prompt.append("}\n\n");
        prompt.append("반드시 위 JSON 형식으로만 응답하고, 다른 설명은 포함하지 마세요.");
        
        return prompt.toString();
    }

    /**
     * 중요한 소스 파일들을 프롬프트에 추가 (토큰 제한 고려)
     */
    private void appendImportantSourceFiles(StringBuilder prompt, Map<String, String> sourceFiles, int maxChars) {
        int currentChars = 0;
        
        // 파일 우선순위 정의
        String[] highPriorityExtensions = {
            ".java", ".kt", ".py", ".js", ".ts", ".go", ".rs", ".cpp", ".cs"
        };
        String[] configExtensions = {
            "pom.xml", "package.json", "build.gradle", "Cargo.toml", "requirements.txt"
        };
        
        // 1. 설정 파일 먼저
        for (String configFile : configExtensions) {
            for (Map.Entry<String, String> entry : sourceFiles.entrySet()) {
                if (entry.getKey().endsWith(configFile) && currentChars < maxChars) {
                    String snippet = truncateFile(entry.getValue(), 1000);
                    prompt.append(String.format("## %s\n```\n%s\n```\n\n", entry.getKey(), snippet));
                    currentChars += snippet.length();
                }
            }
        }
        
        // 2. 주요 소스 파일
        for (String ext : highPriorityExtensions) {
            for (Map.Entry<String, String> entry : sourceFiles.entrySet()) {
                if (entry.getKey().endsWith(ext) && currentChars < maxChars) {
                    // Controller, Service, Main 등 중요한 파일 우선
                    if (isImportantFile(entry.getKey())) {
                        String snippet = truncateFile(entry.getValue(), 800);
                        prompt.append(String.format("## %s\n```\n%s\n```\n\n", entry.getKey(), snippet));
                        currentChars += snippet.length();
                    }
                }
            }
        }
        
        // 3. 파일 목록만 (전체 구조 파악용)
        if (currentChars < maxChars) {
            prompt.append("## 전체 파일 목록\n");
            sourceFiles.keySet().stream()
                .limit(50)
                .forEach(path -> prompt.append("- ").append(path).append("\n"));
            prompt.append("\n");
        }
    }

    /**
     * 중요한 파일인지 판단
     */
    private boolean isImportantFile(String path) {
        String lowerPath = path.toLowerCase();
        return lowerPath.contains("controller") ||
               lowerPath.contains("service") ||
               lowerPath.contains("repository") ||
               lowerPath.contains("model") ||
               lowerPath.contains("entity") ||
               lowerPath.contains("dto") ||
               lowerPath.contains("config") ||
               lowerPath.contains("main") ||
               lowerPath.contains("app") ||
               lowerPath.contains("application") ||
               lowerPath.contains("index") ||
               lowerPath.contains("router") ||
               lowerPath.contains("handler");
    }

    /**
     * 파일 내용 잘라내기
     */
    private String truncateFile(String content, int maxLength) {
        if (content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "\n... (파일 내용 생략) ...";
    }

    /**
     * 이력서 응답 파싱
     */
    private AnalysisResponseDto.ResumeContent parseResumeResponse(String response) {
        try {
            // JSON 부분만 추출 (```json ... ``` 제거)
            String jsonContent = extractJson(response);
            JsonNode node = objectMapper.readTree(jsonContent);
            
            return AnalysisResponseDto.ResumeContent.builder()
                    .overview(node.path("overview").asText())
                    .keyFeatures(parseArray(node.path("keyFeatures")))
                    .techStack(parseArray(node.path("techStack")))
                    .technicalHighlights(parseArray(node.path("technicalHighlights")))
                    .achievements(node.path("achievements").asText())
                    .build();
        } catch (Exception e) {
            log.error("Error parsing resume response", e);
            return createDefaultResumeContent();
        }
    }

    /**
     * 포트폴리오 응답 파싱
     */
    private AnalysisResponseDto.PortfolioContent parsePortfolioResponse(String response) {
        try {
            String jsonContent = extractJson(response);
            JsonNode node = objectMapper.readTree(jsonContent);
            
            return AnalysisResponseDto.PortfolioContent.builder()
                    .background(node.path("background").asText())
                    .functionalRequirements(parseArray(node.path("functionalRequirements")))
                    .coreImplementations(parseArray(node.path("coreImplementations")))
                    .technicalChallenges(parseArray(node.path("technicalChallenges")))
                    .problemSolving(parseArray(node.path("problemSolving")))
                    .testingAndQuality(node.path("testingAndQuality").asText())
                    .futureImprovements(node.path("futureImprovements").asText())
                    .build();
        } catch (Exception e) {
            log.error("Error parsing portfolio response", e);
            return createDefaultPortfolioContent();
        }
    }

    private String extractJson(String response) {
        // ```json ... ``` 형태에서 JSON 부분만 추출
        if (response.contains("```json")) {
            int start = response.indexOf("```json") + 7;
            int end = response.lastIndexOf("```");
            if (end > start) {
                return response.substring(start, end).trim();
            }
        } else if (response.contains("```")) {
            int start = response.indexOf("```") + 3;
            int end = response.lastIndexOf("```");
            if (end > start) {
                return response.substring(start, end).trim();
            }
        }
        return response.trim();
    }

    private List<String> parseArray(JsonNode arrayNode) {
        List<String> result = new ArrayList<>();
        if (arrayNode.isArray()) {
            arrayNode.forEach(item -> result.add(item.asText()));
        }
        return result;
    }

    private AnalysisResponseDto.ResumeContent createDefaultResumeContent() {
        return AnalysisResponseDto.ResumeContent.builder()
                .overview("프로젝트 분석 중 오류가 발생했습니다.")
                .keyFeatures(List.of())
                .techStack(List.of())
                .technicalHighlights(List.of())
                .achievements("")
                .build();
    }

    private AnalysisResponseDto.PortfolioContent createDefaultPortfolioContent() {
        return AnalysisResponseDto.PortfolioContent.builder()
                .background("프로젝트 분석 중 오류가 발생했습니다.")
                .functionalRequirements(List.of())
                .coreImplementations(List.of())
                .technicalChallenges(List.of())
                .problemSolving(List.of())
                .testingAndQuality("")
                .futureImprovements("")
                .build();
    }
}