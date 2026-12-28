package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.dto.DashboardDtos.AdminDashboard;
import com.gym.dto.DashboardDtos.MemberDashboard;
import com.gym.security.SecurityUtils;
import com.gym.service.DashboardService;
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

    @GetMapping("/admin")
    public ApiResponse<AdminDashboard> admin() {
        return ApiResponse.ok(dashboardService.adminDashboard());
    }

    @GetMapping("/member")
    public ApiResponse<MemberDashboard> member() {
        return ApiResponse.ok(dashboardService.memberDashboard(SecurityUtils.currentUserId()));
    }
}
