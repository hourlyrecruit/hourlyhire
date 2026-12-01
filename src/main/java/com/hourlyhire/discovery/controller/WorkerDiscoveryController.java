package com.hourlyhire.discovery.controller;

import com.hourlyhire.discovery.dto.request.WorkerSearchRequest;
import com.hourlyhire.discovery.dto.response.WorkerSearchResponse;
import com.hourlyhire.discovery.service.WorkerDiscoveryService;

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
public class WorkerDiscoveryController {

    private final WorkerDiscoveryService workerDiscoveryService;

    public WorkerDiscoveryController(
            WorkerDiscoveryService workerDiscoveryService) {
        this.workerDiscoveryService = workerDiscoveryService;
    }

    @GetMapping("/workers")
    @PreAuthorize("hasRole('EMPLOYER')")
    public WorkerSearchResponse searchWorkers(
            @Valid @ModelAttribute WorkerSearchRequest request) {

        return workerDiscoveryService.searchWorkers(request);
    }
}