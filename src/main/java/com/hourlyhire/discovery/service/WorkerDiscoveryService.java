package com.hourlyhire.discovery.service;

import com.hourlyhire.discovery.dto.request.WorkerSearchRequest;
import com.hourlyhire.discovery.dto.response.WorkerSearchResponse;

public interface WorkerDiscoveryService {

    WorkerSearchResponse searchWorkers(WorkerSearchRequest request);
}
