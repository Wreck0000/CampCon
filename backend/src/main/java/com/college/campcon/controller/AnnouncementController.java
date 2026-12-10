package com.college.campcon.controller;

import com.college.campcon.dto.AnnouncementResponse;
import com.college.campcon.dto.CreateAnnouncementRequest;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.CampusFeedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
@Tag(name = "Announcements", description = "College announcements (everyone can view; TEACHER/ADMIN can post and delete)")
public class AnnouncementController {

    private final CampusFeedService campusFeedService;

    @GetMapping
    @Operation(summary = "List college announcements (pinned first, newest first)")
    public Page<AnnouncementResponse> listAnnouncements(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return campusFeedService.listAnnouncements(category, page, size);
    }

    @PostMapping
    @Operation(summary = "Post a new college announcement (TEACHER or ADMIN only)")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateAnnouncementRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(campusFeedService.createAnnouncement(principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an announcement (author or ADMIN only)")
    public ResponseEntity<Void> deleteAnnouncement(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        campusFeedService.deleteAnnouncement(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
