package com.hourlyhire.ai.dto.response;

import com.hourlyhire.workforce.enums.VerificationStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class AiWorkerProfileResponseDto {

    private Long workerId;

    private String username;

    private String bio;

    private String profilePhotoUrl;

    private VerificationStatus verificationStatus;

    private List<String> skills;

    private String aiSummary;

    private boolean advisoryOnly;
}
