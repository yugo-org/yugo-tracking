package com.yugo.tracking.client;

import com.yugo.tracking.dto.feign.StopDetailDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "yugo-route")
public interface RouteServiceClient {

    // Returns all stops with lat/lon for a given route — cached on startup
    @GetMapping("/api/v1/routes/{routeId}/stops")
    List<StopDetailDto> getStopsForRoute(@PathVariable UUID routeId);
}