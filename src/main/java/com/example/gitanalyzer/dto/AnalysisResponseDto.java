package com.example.gitanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResponseDto {
    private RepositoryInfo repositoryInfo;
    private ResumeContent resumeContent;
    private PortfolioContent portfolioContent;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RepositoryInfo {
        private String name;
        private String fullName;
        private String description;
        private String url;
        private String owner;
        private Map<String, Long> languages;
        private Integer stars;
        private Integer forks;
        private List<String> topics;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumeContent {
        private String projectName;
        private String overview;
        private List<String> keyFeatures;
        private List<String> techStack;
        private List<String> technicalHighlights;
        private String achievements;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PortfolioContent {
        private String background;
        private List<String> functionalRequirements;
        private List<String> coreImplementations;
        private List<String> technicalChallenges;
        private List<String> problemSolving;
        private String testingAndQuality;
        private String futureImprovements;
    }
}
