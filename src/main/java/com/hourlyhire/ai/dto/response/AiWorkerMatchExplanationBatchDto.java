
package com.hourlyhire.ai.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class AiWorkerMatchExplanationBatchDto {

    private List<AiWorkerMatchExplanationDto> explanations;
}
