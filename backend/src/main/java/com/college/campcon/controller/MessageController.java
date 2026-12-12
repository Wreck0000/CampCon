
package com.college.campcon.controller;

import com.college.campcon.dto.MessageResponse;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Messages", description = "Chat message history and management")
public class MessageController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    // Retrieve message history
    @GetMapping("/{roomId}/messages")
    @Operation(summary = "Fetch paginated message history")
    public Page<MessageResponse> getRoomMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return chatService.getRoomMessages(
                principal.getId(), roomId, page, size
        );
    }

    // Edit a message
    @PatchMapping("/{roomId}/messages/{messageId}")
    @Operation(summary = "Edit your own message")
    public MessageResponse editMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @PathVariable UUID messageId,
            @RequestBody Map<String, String> body
    ) {
        MessageResponse updated = chatService.editMessage(
                principal.getId(),
                roomId,
                messageId,
                body.get("content")
        );

        // Broadcast the edited message
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                updated
        );

        return updated;
    }

    // Delete a message
    @DeleteMapping("/{roomId}/messages/{messageId}")
    @Operation(summary = "Delete your own message")
    public ResponseEntity<Void> deleteMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID roomId,
            @PathVariable UUID messageId
    ) {
        chatService.deleteMessage(
                principal.getId(),
                roomId,
                messageId
        );

        // Broadcast the deletion
       messagingTemplate.convertAndSend(
        "/topic/room/" + roomId,
        (Object) Map.of(
                "type", "DELETE",
                "id", messageId,
                "roomId", roomId
        )
);

        return ResponseEntity.noContent().build();
    }
}
