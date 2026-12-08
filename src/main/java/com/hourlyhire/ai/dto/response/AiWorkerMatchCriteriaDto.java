
package com.hourlyhire.ai.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

import com.hourlyhire.workforce.enums.ProficiencyLevel;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiWorkerMatchCriteriaDto {

    private List<String> skillNames;

    private ProficiencyLevel proficiencyLevel;

    private String city;

    private String state;

    private String pincode;

    private OffsetDateTime availableFrom;

    private OffsetDateTime availableTo;
}
