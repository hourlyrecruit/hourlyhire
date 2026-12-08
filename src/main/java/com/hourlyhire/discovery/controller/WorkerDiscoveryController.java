package com.hourlyhire.discovery.controller;

import com.hourlyhire.discovery.dto.request.WorkerSearchRequest;
import com.hourlyhire.discovery.dto.response.WorkerSearchResponse;
import com.hourlyhire.discovery.service.WorkerDiscoveryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/discovery")
@Tag(name = "13 Worker Discovery",
        description = "APIs for employers to discover and search available workers"
)
public class WorkerDiscoveryController {

    private final WorkerDiscoveryService workerDiscoveryService;

    public WorkerDiscoveryController(
            WorkerDiscoveryService workerDiscoveryService) {
        this.workerDiscoveryService = workerDiscoveryService;
    }

    @GetMapping("/workers")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "Search available workers",
            description = """
                    Allows authenticated employers to search for workers
                    based on supported search filters such as skills
                    and service area.

                    Only users with the EMPLOYER role can access this endpoint.
                    """
    )
    public WorkerSearchResponse searchWorkers(
            @Parameter(
                    description = "Worker search filters such as skills and service area"
            )
            @Valid @ModelAttribute WorkerSearchRequest request) {

        return workerDiscoveryService.searchWorkers(request);
    }
}