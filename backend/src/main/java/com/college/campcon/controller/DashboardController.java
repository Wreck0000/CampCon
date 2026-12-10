package com.college.campcon.controller;

import com.college.campcon.dto.DashboardResponse;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.CampusFeedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "College app home summary for dashboard boxes/tiles")
public class DashboardController {

    private final CampusFeedService campusFeedService;

    @GetMapping
    @Operation(summary = "Get college dashboard summary (counts and latest feed items)")
    public ResponseEntity<DashboardResponse> getDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(campusFeedService.getDashboard(principal.getId()));
    }
}
