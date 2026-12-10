package com.college.campcon.controller;

import com.college.campcon.dto.CreateNewsRequest;
import com.college.campcon.dto.NewsResponse;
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
@RequestMapping("/api/news")
@RequiredArgsConstructor
@Tag(name = "Campus News", description = "College news feed (everyone can view; TEACHER/ADMIN can post and delete)")
public class NewsController {

    private final CampusFeedService campusFeedService;

    @GetMapping
    @Operation(summary = "List campus news posts (newest first)")
    public Page<NewsResponse> listNews(
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return campusFeedService.listNews(tag, page, size);
    }

    @PostMapping
    @Operation(summary = "Publish a campus news post (TEACHER or ADMIN only)")
    public ResponseEntity<NewsResponse> createNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateNewsRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(campusFeedService.createNews(principal.getId(), request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a campus news post (author or ADMIN only)")
    public ResponseEntity<Void> deleteNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id
    ) {
        campusFeedService.deleteNews(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
