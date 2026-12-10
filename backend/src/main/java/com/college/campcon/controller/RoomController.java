package com.college.campcon.controller;

import com.college.campcon.dto.*;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Chat Rooms", description = "Discord-style DMs, group servers, public group discovery, and role-based member management")
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    @Operation(summary = "List all rooms for the authenticated user sorted by latest activity")
    public ResponseEntity<List<RoomResponse>> getMyRooms(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(roomService.getMyRooms(principal.getId()));
    }

    @GetMapping("/discover")
    @Operation(summary = "Discover public college groups you have not joined yet")
    public ResponseEntity<List<RoomResponse>> discoverPublicGroups(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(roomService.discoverPublicGroups(principal.getId()));
    }

    @PostMapping("/direct")
    @Operation(summary = "Start or open an existing 1-on-1 direct message room")
    public ResponseEntity<RoomResponse> createOrGetDirectRoom(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateDirectRoomRequest request
    ) {
        RoomService.DirectRoomResult result = roomService.createOrGetDirectRoom(
                principal.getId(),
                request.targetUserId()
        );
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.room());
    }

    @PostMapping("/group")
    @Operation(summary = "Create a new group chat room (creator becomes ADMIN)")
    public ResponseEntity<RoomResponse> createGroupRoom(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateGroupRoomRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.createGroupRoom(principal.getId(), request));
    }

    @PostMapping("/{roomId}/join")
    @Operation(summary = "Join a public group chat room")
    public ResponseEntity<RoomResponse> joinPublicGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId
    ) {
        return ResponseEntity.ok(roomService.joinPublicGroup(principal.getId(), roomId));
    }

    @GetMapping("/{roomId}")
    @Operation(summary = "Get room details and member list (members only)")
    public ResponseEntity<RoomDetailResponse> getRoomDetails(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId
    ) {
        return ResponseEntity.ok(roomService.getRoomDetails(principal.getId(), roomId));
    }

    @PostMapping("/{roomId}/members")
    @Operation(summary = "Add a student to a group room (ADMIN only)")
    public ResponseEntity<RoomMemberResponse> addMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @Valid @RequestBody AddMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomService.addMember(principal.getId(), roomId, request.userId()));
    }

    @DeleteMapping("/{roomId}/members/{userId}")
    @Operation(summary = "Remove a member from a group room (ADMIN only)")
    public ResponseEntity<Void> removeMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @PathVariable UUID userId
    ) {
        roomService.removeMember(principal.getId(), roomId, userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{roomId}/leave")
    @Operation(summary = "Leave a group room")
    public ResponseEntity<Void> leaveGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId
    ) {
        roomService.leaveGroup(principal.getId(), roomId);
        return ResponseEntity.noContent().build();
    }
}
