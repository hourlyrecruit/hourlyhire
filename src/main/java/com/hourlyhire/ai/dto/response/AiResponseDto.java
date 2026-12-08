package com.hourlyhire.ai.dto.response;

public class AiResponseDto {

    private String suggestion;
    private boolean advisoryOnly;

    public AiResponseDto() {
    }

    public AiResponseDto(String suggestion, boolean advisoryOnly) {
        this.suggestion = suggestion;
        this.advisoryOnly = advisoryOnly;
    }

    public String getSuggestion() {
        return suggestion;
    }

    public void setSuggestion(String suggestion) {
        this.suggestion = suggestion;
    }

    public boolean isAdvisoryOnly() {
        return advisoryOnly;
    }

    public void setAdvisoryOnly(boolean advisoryOnly) {
        this.advisoryOnly = advisoryOnly;
    }
}
