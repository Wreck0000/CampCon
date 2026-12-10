package com.college.campcon.controller;

import com.college.campcon.dto.MessageResponse;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Messages", description = "Paginated chat message history")
public class MessageController {

    private final ChatService chatService;

    @GetMapping("/{roomId}/messages")
    @Operation(summary = "Fetch paginated message history for a room (newest first)")
    public Page<MessageResponse> getRoomMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return chatService.getRoomMessages(principal.getId(), roomId, page, size);
    }
}
