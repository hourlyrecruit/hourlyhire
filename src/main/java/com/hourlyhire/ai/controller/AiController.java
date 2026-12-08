
package com.hourlyhire.ai.controller;

import com.hourlyhire.ai.dto.request.AiRequestDto;
import com.hourlyhire.ai.dto.response.AiResponseDto;
import com.hourlyhire.ai.dto.response.AiWorkerProfileResponseDto;
import com.hourlyhire.ai.dto.response.AiWorkerMatchResponseDto;
import com.hourlyhire.ai.service.AiService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
@Tag(
        name = "14 AI Assistant",
        description = "AI-powered assistance, worker profile summaries and worker matching"
)
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    // ==================================================
    // 1. IMPROVE EMPLOYER WORK REQUIREMENT
    // ==================================================

    @PostMapping("/assist")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(
            summary = "Improve work requirements using AI",
            description = """
                    Accepts an employer's original work requirement
                    and generates a clearer, professional description.

                    Only authenticated employers can access this endpoint.
                    The generated suggestion must be reviewed by the employer
                    before publishing.
                    """
    )
    public ResponseEntity<AiResponseDto> assistWithWorkRequirement(
            @Parameter(description = "Employer's original work requirement")
            @Valid @RequestBody AiRequestDto request
    ) {

        String suggestion = aiService.improveWorkRequirement(
                request.getText()
        );

        AiResponseDto response = new AiResponseDto(
                suggestion,
                true
        );

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 2. GENERATE AI WORKER PROFILE SUMMARY
    // ==================================================

    @PostMapping("/workers/{workerId}/profile")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(
            summary = "Generate AI summary of a worker profile",
            description = """
                    Retrieves a worker's public profile and active skills,
                    then generates an AI-powered summary.

                    Only authenticated employers can access this endpoint.
                    Only active, verified and discoverable worker profiles
                    are available.
                    """
    )
    public ResponseEntity<AiWorkerProfileResponseDto> getWorkerProfileSummary(
            @Parameter(description = "Worker profile ID")
            @PathVariable Long workerId
    ) {

        AiWorkerProfileResponseDto response =
                aiService.getWorkerProfileSummary(workerId);

        return ResponseEntity.ok(response);
    }

    // ==================================================
    // 3. AI-POWERED WORKER MATCHING WITH EXPLANATIONS
    // ==================================================

    @PostMapping("/workers/match")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(
            summary = "Find matching workers with AI explanations",
            description = """
                    Accepts an employer's natural-language worker requirement.

                    1. Groq extracts skills and location criteria.
                    2. Backend resolves skills to actual database records.
                    3. Discovery searches eligible worker profiles.
                    4. AI generates an explanation for each returned worker.

                    Only authenticated employers can access this endpoint.
                    AI explanations are advisory and do not determine
                    worker eligibility.
                    """
    )
    public ResponseEntity<AiWorkerMatchResponseDto> matchWorkers(
            @Parameter(description = "Employer's worker requirement")
            @Valid @RequestBody AiRequestDto request
    ) {

        AiWorkerMatchResponseDto response =
                aiService.matchWorkers(request.getText());

        return ResponseEntity.ok(response);
    }
}
