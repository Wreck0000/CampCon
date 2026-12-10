package com.college.campcon.controller;

import com.college.campcon.dto.AssignmentResponse;
import com.college.campcon.dto.CreateAssignmentRequest;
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
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
@Tag(name = "Assignments", description = "Course assignments (everyone can view; TEACHER/ADMIN can post and delete)")
public class AssignmentController {

    private final CampusFeedService campusFeedService;

    @GetMapping
    @Operation(summary = "List assignments ordered by due date")
    public Page<AssignmentResponse> listAssignments(
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return campusFeedService.listAssignments(subject, page, size);
    }

    @PostMapping
    @Operation(summary = "Post a new assignment (TEACHER or ADMIN only)")
    public ResponseEntity<AssignmentResponse> createAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateAssignmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(campusFeedService.createAssignment(principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an assignment (creator or ADMIN only)")
    public ResponseEntity<Void> deleteAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        campusFeedService.deleteAssignment(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
