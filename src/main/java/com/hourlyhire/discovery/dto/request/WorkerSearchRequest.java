
package com.hourlyhire.discovery.dto.request;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkerSearchRequest {

    @Positive(message = "Skill ID must be positive")
    private Long skillId;

    // Multiple skill filtering (ANY / OR matching)
    @Size(
            min = 1,
            max = 20,
            message = "Select between 1 and 20 skills"
    )
    private List<@NotNull @Positive Long> skillIds;

    @Positive(message = "Service area ID must be positive")
    private Long serviceAreaId;

    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;

    @Size(max = 100, message = "State cannot exceed 100 characters")
    private String state;

    @Pattern(
            regexp = "^[0-9]{6}$",
            message = "Pincode must contain exactly 6 digits"
    )
    private String pincode;

    private OffsetDateTime availableFrom;

    private OffsetDateTime availableTo;

    @Min(value = 0, message = "Page number cannot be negative")
    private int page = 0;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size cannot exceed 100")
    private int size = 20;

    @Pattern(
            regexp = "^(createdAt|workerId),(asc|desc)$",
            message = "Sort must be createdAt,asc; createdAt,desc; workerId,asc; or workerId,desc"
    )
    private String sort = "createdAt,desc";

    @JsonIgnore
    @AssertTrue(
            message = "Both availableFrom and availableTo must be provided together"
    )
    public boolean isAvailabilityRangeComplete() {
        return (availableFrom == null && availableTo == null)
                || (availableFrom != null && availableTo != null);
    }

    @JsonIgnore
    @AssertTrue(
            message = "availableTo must be later than availableFrom"
    )
    public boolean isAvailabilityRangeValid() {
        return availableFrom == null
                || availableTo == null
                || availableTo.isAfter(availableFrom);
    }
}
