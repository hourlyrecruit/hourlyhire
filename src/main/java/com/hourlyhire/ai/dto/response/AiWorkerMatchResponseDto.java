
package com.hourlyhire.ai.dto.response;

import com.hourlyhire.discovery.dto.response.WorkerSearchResponse;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class AiWorkerMatchResponseDto {

    private String requirement;

    private AiWorkerMatchCriteriaDto criteria;

    private WorkerSearchResponse searchResults;

    private List<AiWorkerMatchExplanationDto> explanations;

    private boolean advisoryOnly;
}
