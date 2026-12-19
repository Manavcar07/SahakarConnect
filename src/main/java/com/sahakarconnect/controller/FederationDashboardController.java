
package com.sahakarconnect.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.service.FederationDashboardService;

@RestController
@RequestMapping("/api/federation/dashboard")
public class FederationDashboardController {

    private final FederationDashboardService dashboardService;

    public FederationDashboardController(
            FederationDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // Federation Admin Dashboard Overview
    // SecurityConfig protects /api/federation/**

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getDashboardOverview() {

        Map<String, Object> dashboard =
                dashboardService.getDashboardOverview();

        return ResponseEntity.ok(dashboard);
    }
}
