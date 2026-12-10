package com.college.campcon.controller;

import com.college.campcon.dto.MessageResponse;
import com.college.campcon.dto.SendMessageRequest;
import com.college.campcon.security.UserPrincipal;
import com.college.campcon.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.send")
    public void sendRoomMessage(@Payload @Valid SendMessageRequest request, Principal principal) {
        UUID senderId = extractUserId(principal);
        MessageResponse savedMessage = chatService.saveMessage(
                request.roomId(),
                senderId,
                request.content()
        );
        messagingTemplate.convertAndSend(
                "/topic/room/" + savedMessage.roomId(),
                savedMessage
        );
    }

    @MessageExceptionHandler
    public void handleMessageException(Exception ex, Principal principal) {
        log.warn("STOMP message rejected for user={}: {}",
                principal != null ? principal.getName() : "anonymous",
                ex.getMessage());
    }

    private UUID extractUserId(Principal principal) {
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof UserPrincipal user) {
            return user.getId();
        }
        if (principal != null) {
            return UUID.fromString(principal.getName());
        }
        throw new IllegalStateException("Unauthenticated STOMP session");
    }
}
