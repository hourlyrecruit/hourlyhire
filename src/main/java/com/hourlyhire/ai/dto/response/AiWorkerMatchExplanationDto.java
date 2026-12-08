
package com.hourlyhire.ai.dto.response;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiWorkerMatchExplanationDto {

    private Long workerId;

    private String explanation;

    private boolean skillMatch;

    private boolean proficiencyMatch;

    private boolean locationMatch;

    private boolean advisoryOnly;
}
