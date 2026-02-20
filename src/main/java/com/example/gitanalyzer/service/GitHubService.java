package com.example.gitanalyzer.service;

import com.example.gitanalyzer.dto.github.GitHubContentDto;
import com.example.gitanalyzer.dto.github.GitHubRepositoryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;


import java.util.Base64;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitHubService {

    @Qualifier("githubWebClient")
    private final WebClient githubWebClient;

    /**
     * GitHub 레포지토리 정보 조회
     */
    public Mono<GitHubRepositoryDto> getRepository(String owner, String repo, String token) {
        log.info("Fetching repository: {}/{}", owner, repo);
        
        return githubWebClient.get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToMono(GitHubRepositoryDto.class)
                .doOnSuccess(repository -> log.info("Successfully fetched repository: {}", repository.getFullName()))
                .doOnError(error -> log.error("Error fetching repository: {}", error.getMessage()));
    }

    /**
     * 레포지토리에서 사용된 언어 통계 조회
     */
    public Mono<Map<String, Long>> getLanguages(String owner, String repo, String token) {
        log.info("Fetching languages for: {}/{}", owner, repo);
        
        return githubWebClient.get()
                .uri("/repos/{owner}/{repo}/languages", owner, repo)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Long>>() {})
                .doOnSuccess(languages -> log.info("Successfully fetched languages: {}", languages.keySet()));
    }

    /**
     * README 파일 내용 조회
     */
    public Mono<String> getReadme(String owner, String repo, String token) {
        log.info("Fetching README for: {}/{}", owner, repo);
        
        return githubWebClient.get()
                .uri("/repos/{owner}/{repo}/readme", owner, repo)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToMono(GitHubContentDto.class)
                .map(content -> {
                    if (content.getContent() != null) {
                        return new String(Base64.getDecoder().decode(content.getContent()));
                    }
                    return "";
                })
                .doOnSuccess(readme -> log.info("Successfully fetched README, length: {}", readme.length()))
                .onErrorReturn("");
    }

    /**
     * 레포지토리의 루트 디렉토리 내용 조회
     */
    public Mono<List<GitHubContentDto>> getContents(String owner, String repo, String token) {
        log.info("Fetching contents for: {}/{}", owner, repo);
        
        return githubWebClient.get()
                .uri("/repos/{owner}/{repo}/contents", owner, repo)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToFlux(GitHubContentDto.class)
                .collectList()
                .doOnSuccess(contents -> log.info("Successfully fetched {} files", contents.size()));
    }

    /**
     * 특정 파일 내용 조회
     */
    public Mono<String> getFileContent(String owner, String repo, String path, String token) {
        log.info("Fetching file content: {}/{}/{}", owner, repo, path);
        
        return githubWebClient.get()
                .uri("/repos/{owner}/{repo}/contents/{path}", owner, repo, path)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToMono(GitHubContentDto.class)
                .map(content -> {
                    // ===== 상세 진단 로깅 =====
                    log.debug("📦 DTO received - name: {}, type: {}, encoding: {}, content null? {}, size: {}", 
                        content.getName(), 
                        content.getType(),
                        content.getEncoding(), 
                        content.getContent() == null,
                        content.getSize());
                    
                    if (content.getContent() == null) {
                        log.warn("❌ Content is NULL for: {} (type: {}, size: {})", path, content.getType(), content.getSize());
                        return "";
                    }
                    
                    if (!"base64".equals(content.getEncoding())) {
                        log.warn("❌ Encoding is '{}' (not base64) for: {}", content.getEncoding(), path);
                        return "";
                    }
                    
                    try {
                        // GitHub API는 Base64를 76자마다 줄바꿈해서 반환함
                        // Java Base64 디코더는 줄바꿈을 허용하지 않으므로 명시적 제거!
                        String base64Content = content.getContent()
                                .replace("\n", "")
                                .replace("\r", "")
                                .replace(" ", "");
                        String decoded = new String(Base64.getDecoder().decode(base64Content));
                        log.debug("✅ Decoded successfully: {} → {}bytes", path, decoded.length());
                        return decoded;
                    } catch (Exception e) {
                        log.error("❌ Base64 decode failed for {}: {}", path, e.getMessage());
                        return "";
                    }
                })
                .doOnSuccess(fileContent -> {
                    if (fileContent.isEmpty()) {
                        log.warn("⚠️ Final result is EMPTY for: {}", path);
                    } else {
                        log.info("Successfully fetched file, length: {}", fileContent.length());
                    }
                })
                .onErrorResume(e -> {
                    log.error("❌ HTTP Error fetching {}: {}", path, e.getMessage());
                    return Mono.just("");
                });
    }

    /**
     * 레포지토리의 주요 파일들 조회 (pom.xml, package.json, build.gradle 등)
     */
    public Mono<Map<String, String>> getImportantFiles(String owner, String repo, String token) {
        log.info("Fetching important files for: {}/{}", owner, repo);
        
        String[] importantFiles = {
            "pom.xml",
            "build.gradle",
            "package.json",
            "requirements.txt",
            "Cargo.toml",
            "go.mod"
        };
        
        return Mono.zip(
            fetchFileIfExists(owner, repo, "pom.xml", token),
            fetchFileIfExists(owner, repo, "build.gradle", token),
            fetchFileIfExists(owner, repo, "package.json", token),
            fetchFileIfExists(owner, repo, "requirements.txt", token)
        ).map(tuple -> Map.of(
            "pom.xml", tuple.getT1(),
            "build.gradle", tuple.getT2(),
            "package.json", tuple.getT3(),
            "requirements.txt", tuple.getT4()
        ));
    }

    /**
     * 레포지토리의 모든 소스 코드 파일 재귀적으로 가져오기
     * 주의: 큰 레포지토리는 시간이 오래 걸릴 수 있음
     */
    public Mono<Map<String, String>> getAllSourceFiles(String owner, String repo, String token) {
        log.info("Fetching all source files for: {}/{}", owner, repo);
        return fetchDirectoryRecursively(owner, repo, "", token)
                .doOnSuccess(files -> log.info("Fetched {} source files", files.size()));
    }

    /**
     * 디렉토리를 재귀적으로 탐색하여 모든 소스 파일 수집
     */
    private Mono<Map<String, String>> fetchDirectoryRecursively(
            String owner, String repo, String path, String token) {
        
        String uri = path.isEmpty() 
            ? "/repos/{owner}/{repo}/contents" 
            : "/repos/{owner}/{repo}/contents/{path}";
        
        return githubWebClient.get()
                .uri(uri, owner, repo, path)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .bodyToFlux(GitHubContentDto.class)
                .flatMap(content -> {
                    // 디렉토리면 재귀적으로 탐색
                    if ("dir".equals(content.getType())) {
                        if (shouldSkipDirectory(content.getName())) {
                            return Flux.empty();
                        }
                        // 재귀 호출 결과를 Flux<Entry>로 변환
                        return fetchDirectoryRecursively(owner, repo, content.getPath(), token)
                                .flatMapMany(map -> reactor.core.publisher.Flux.fromIterable(map.entrySet()));
                    } 
                    // 파일이면 내용 가져오기
                    else if ("file".equals(content.getType()) && isSourceFile(content.getName())) {
                        if (content.getSize() != null && content.getSize() > 1_000_000) {
                            log.debug("Skipping large file: {} ({}bytes)", content.getPath(), content.getSize());
                            return Flux.empty();
                        }
                        
                        // 파일 내용을 Entry로 변환
                        return getFileContent(owner, repo, content.getPath(), token)
                                // .filter() 임시 제거 - 진단용
                                .map(fileContent -> {
                                    if (fileContent == null || fileContent.isEmpty()) {
                                        log.warn("⚠️ EMPTY file content for: {}", content.getPath());
                                        return null;  // null 반환하여 다음에서 필터링
                                    }
                                    log.debug("✅ Added file: {} ({}chars)", content.getPath(), fileContent.length());
                                    return Map.entry(content.getPath(), fileContent);
                                })
                                .filter(entry -> entry != null)  // null Entry만 필터링
                                .flux()
                                .onErrorResume(e -> {
                                    log.warn("Failed to fetch file {}: {}", content.getPath(), e.getMessage());
                                    return Flux.empty();
                                });
                    }
                    return Flux.empty();
                })
                .collectMap(Map.Entry::getKey, Map.Entry::getValue);
    }

    /**
     * 제외할 디렉토리 판단
     */
    private boolean shouldSkipDirectory(String dirName) {
        String[] skipDirs = {
            "node_modules", ".git", ".github", "target", "build", 
            "dist", "out", "bin", ".idea", ".vscode", "__pycache__",
            "vendor", ".gradle", ".mvn", "coverage"
        };
        
        for (String skip : skipDirs) {
            if (dirName.equals(skip) || dirName.startsWith(".")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 소스 코드 파일 여부 판단
     */
    private boolean isSourceFile(String fileName) {
        String[] sourceExtensions = {
            // Java/Kotlin
            ".java", ".kt", ".scala", ".groovy",
            // JavaScript/TypeScript
            ".js", ".jsx", ".ts", ".tsx", ".mjs", ".cjs",
            // Python
            ".py", ".pyx", ".pyi",
            // C/C++
            ".c", ".cpp", ".cc", ".cxx", ".h", ".hpp",
            // C#
            ".cs", ".csx",
            // Go
            ".go",
            // Rust
            ".rs",
            // Ruby
            ".rb",
            // PHP
            ".php",
            // Swift
            ".swift",
            // Dart
            ".dart",
            // SQL
            ".sql",
            // Shell
            ".sh", ".bash",
            // Config/Build files
            ".xml", ".gradle", ".json", ".yaml", ".yml", ".toml",
            ".properties", ".conf", ".config",
            // Web
            ".html", ".css", ".scss", ".sass", ".less",
            ".vue", ".svelte",
            // Others
            ".md", ".txt"
        };
        
        String lowerFileName = fileName.toLowerCase();
        for (String ext : sourceExtensions) {
            if (lowerFileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private Mono<String> fetchFileIfExists(String owner, String repo, String path, String token) {
        return getFileContent(owner, repo, path, token)
                .onErrorReturn("");
    }

    /**
     * GitHub URL에서 owner와 repo 추출
     */
    public String[] parseGitHubUrl(String url) {
        // https://github.com/owner/repo 형태에서 추출
        String[] parts = url.replace("https://github.com/", "")
                            .replace("http://github.com/", "")
                            .replace(".git", "")
                            .split("/");
        
        if (parts.length >= 2) {
            return new String[]{parts[0], parts[1]};
        }
        
        throw new IllegalArgumentException("Invalid GitHub URL format");
    }
}