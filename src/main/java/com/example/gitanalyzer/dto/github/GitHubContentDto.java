package com.example.gitanalyzer.dto.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;

@Data
public class GitHubContentDto {
    private String name;
    private String path;
    private String sha;
    private Integer size;
    private String url;
    
    @JsonProperty("html_url")
    private String htmlUrl;
    
    @JsonProperty("git_url")
    private String gitUrl;
    
    @JsonProperty("download_url")
    private String downloadUrl;
    
    private String type; // "file" or "dir"
    private String content; // Base64 encoded
    private String encoding;
}
