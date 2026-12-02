
package com.hourlyhire.discovery.service.impl;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.hourlyhire.discovery.dto.request.WorkerSearchRequest;
import com.hourlyhire.discovery.dto.response.WorkerSearchItemResponse;
import com.hourlyhire.discovery.dto.response.WorkerSearchResponse;
import com.hourlyhire.discovery.repository.WorkerDiscoveryRepository;
import com.hourlyhire.discovery.service.WorkerDiscoveryService;
import com.hourlyhire.workforce.entity.WorkerProfile;
import com.hourlyhire.workforce.repository.WorkerSkillRepository;
import com.hourlyhire.workforce.repository.ServiceAreaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WorkerDiscoveryServiceImpl implements WorkerDiscoveryService {

    private static final ZoneId APPLICATION_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final WorkerDiscoveryRepository workerDiscoveryRepository;
    private final WorkerSkillRepository workerSkillRepository;
    private final ServiceAreaRepository serviceAreaRepository;

    public WorkerDiscoveryServiceImpl(
            WorkerDiscoveryRepository workerDiscoveryRepository,
            WorkerSkillRepository workerSkillRepository,
            ServiceAreaRepository serviceAreaRepository) {

        this.workerDiscoveryRepository = workerDiscoveryRepository;
        this.workerSkillRepository = workerSkillRepository;
        this.serviceAreaRepository = serviceAreaRepository;
    }

    @Override
    public WorkerSearchResponse searchWorkers(WorkerSearchRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Search request cannot be null");
        }

        // Multiple skill filtering - ANY (OR) matching
        Set<Long> skillIdSet = new LinkedHashSet<>();

        if (request.getSkillId() != null) {
            skillIdSet.add(request.getSkillId());
        }

        if (request.getSkillIds() != null) {
            skillIdSet.addAll(request.getSkillIds());
        }

        // Convert skill IDs into comma-separated string
        String skillIds = skillIdSet.isEmpty()
                ? null
                : skillIdSet.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        // Availability filtering
        OffsetDateTime availableFrom = request.getAvailableFrom();
        OffsetDateTime availableTo = request.getAvailableTo();

        ZonedDateTime fromIst = null;
        ZonedDateTime toIst = null;

        if (availableFrom != null && availableTo != null) {

            fromIst = availableFrom.atZoneSameInstant(APPLICATION_ZONE);
            toIst = availableTo.atZoneSameInstant(APPLICATION_ZONE);

            if (!fromIst.toLocalDate().equals(toIst.toLocalDate())) {
                throw new IllegalArgumentException(
                        "Availability search must be within the same IST calendar day");
            }
        }

        // Pagination
        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize()
        );

        // Dynamic sorting
        String sortValue = request.getSort();

        if (sortValue == null || sortValue.isBlank()) {
            sortValue = "createdAt,desc";
        }

        String[] sortParts = sortValue.split(",", 2);

        if (sortParts.length != 2) {
            throw new IllegalArgumentException(
                    "Invalid sort format. Use field,direction");
        }

        String sortField = sortParts[0].trim();
        String sortDirection = sortParts[1].trim();

        // Repository call
        Page<WorkerProfile> workerPage =
                workerDiscoveryRepository.searchWorkers(
                        skillIds,
                        request.getServiceAreaId(),
                        normalize(request.getCity()),
                        normalize(request.getState()),
                        normalize(request.getPincode()),
                        fromIst != null ? fromIst.toLocalDate() : null,
                        fromIst != null ? fromIst.toLocalTime() : null,
                        toIst != null ? toIst.toLocalTime() : null,
                        fromIst != null
                                ? fromIst.getDayOfWeek().name()
                                : null,
                        sortField,
                        sortDirection,
                        pageable
                );

        // Extract worker IDs from the current page
        List<Long> workerIds = workerPage.getContent()
                .stream()
                .map(WorkerProfile::getId)
                .toList();

        // Store skills and service areas by worker ID
        Map<Long, List<String>> skillsByWorker = new HashMap<>();
        Map<Long, List<String>> serviceAreasByWorker = new HashMap<>();

        // Batch fetch related data
        if (!workerIds.isEmpty()) {

            // Fetch all active skills in one query
            workerSkillRepository
                    .findActiveSkillsByWorkerProfileIds(workerIds)
                    .forEach(ws -> skillsByWorker
                            .computeIfAbsent(
                                    ws.getWorkerProfile().getId(),
                                    id -> new ArrayList<>()
                            )
                            .add(ws.getSkill().getName()));

            // Fetch all active service areas in one query
            serviceAreaRepository
                    .findActiveServiceAreasByWorkerProfileIds(workerIds)
                    .forEach(sa -> serviceAreasByWorker
                            .computeIfAbsent(
                                    sa.getWorkerProfile().getId(),
                                    id -> new ArrayList<>()
                            )
                            .add(
                                    sa.getCity()
                                            + ", " + sa.getState()
                                            + ", " + sa.getCountry()
                            ));
        }

        // Map workers to response DTO
        List<WorkerSearchItemResponse> workers =
                workerPage.getContent()
                        .stream()
                        .map(worker -> new WorkerSearchItemResponse(
                                worker.getId(),
                                worker.getBio(),
                                worker.getProfilePhotoUrl(),
                                null,
                                0L,
                                skillsByWorker.getOrDefault(
                                        worker.getId(),
                                        List.of()
                                ),
                                serviceAreasByWorker.getOrDefault(
                                        worker.getId(),
                                        List.of()
                                )
                        ))
                        .toList();

        return new WorkerSearchResponse(
                workers,
                workerPage.getNumber(),
                workerPage.getSize(),
                workerPage.getTotalElements(),
                workerPage.getTotalPages()
        );
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
