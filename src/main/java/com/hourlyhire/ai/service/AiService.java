
package com.hourlyhire.ai.service;

import com.hourlyhire.ai.dto.response.AiWorkerMatchCriteriaDto;
import com.hourlyhire.ai.dto.response.AiWorkerMatchExplanationDto;
import com.hourlyhire.ai.dto.response.AiWorkerMatchResponseDto;
import com.hourlyhire.ai.dto.response.AiWorkerProfileResponseDto;
import com.hourlyhire.discovery.dto.response.WorkerSearchItemResponse;

public interface AiService {

    // 1. Improve employer work requirement
    String improveWorkRequirement(String employerInput);

    // 2. Generate worker profile summary
    String summarizeWorkerProfile(
            String username,
            String bio,
            String skills
    );

    // 3. Retrieve AI worker profile summary
    AiWorkerProfileResponseDto getWorkerProfileSummary(Long workerId);

    // 4. Extract worker matching criteria
    AiWorkerMatchCriteriaDto extractWorkerMatchCriteria(
            String requirement
    );

    // 5. Match workers using AI and Discovery
    AiWorkerMatchResponseDto matchWorkers(String requirement);

    // 6. Generate individual worker match explanation
    AiWorkerMatchExplanationDto generateWorkerMatchExplanation(
            String requirement,
            WorkerSearchItemResponse worker
    );
}
