package com.hourlyhire.ai.dto.request;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiRequestDto {

    @NotBlank(message = "Work requirement cannot be empty")
    @Size(
            min = 10,
            max = 4000,
            message = "Work requirement must be between 10 and 4000 characters"
    )
    private String text;

    public AiRequestDto() {
    }


}
