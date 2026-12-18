package com.ruraledu.controller;

import com.ruraledu.dto.DashboardResponse;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @AuthenticationPrincipal StudentPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getDashboard(principal.studentId()));
    }
}
