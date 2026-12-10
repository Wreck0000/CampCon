package com.college.campcon.security;

import com.college.campcon.entity.User;
import com.college.campcon.repository.ChatRoomMembersRepository;
import com.college.campcon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final String ROOM_TOPIC_PREFIX = "/topic/room/";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ChatRoomMembersRepository chatRoomMembersRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null) {
                authHeader = accessor.getFirstNativeHeader("authorization");
            }
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new MessageDeliveryException(message, "Missing Authorization Bearer token");
            }

            String token = authHeader.substring(7).trim();
            if (token.isEmpty() || !jwtService.isTokenValid(token)) {
                throw new MessageDeliveryException(message, "Invalid or expired JWT token");
            }

            UUID userId = jwtService.extractUserId(token);
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new MessageDeliveryException(message, "User not found"));

            UserPrincipal principal = UserPrincipal.from(user);
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    principal.getAuthorities()
            );
            accessor.setUser(authentication);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            UserPrincipal principal = requireAuthenticatedUser(accessor, message);
            String destination = accessor.getDestination();
            if (destination != null && destination.startsWith(ROOM_TOPIC_PREFIX)) {
                String rawRoomId = destination.substring(ROOM_TOPIC_PREFIX.length());
                UUID roomId;
                try {
                    roomId = UUID.fromString(rawRoomId);
                } catch (IllegalArgumentException ex) {
                    throw new MessageDeliveryException(message, "Invalid room destination");
                }
                if (!chatRoomMembersRepository.existsByChatRoomIdAndUserId(roomId, principal.getId())) {
                    throw new MessageDeliveryException(message, "Forbidden: not a member of room " + roomId);
                }
            }
        } else if (StompCommand.SEND.equals(command)) {
            requireAuthenticatedUser(accessor, message);
        }

        return message;
    }

    private UserPrincipal requireAuthenticatedUser(StompHeaderAccessor accessor, Message<?> message) {
        if (accessor.getUser() instanceof Authentication auth
                && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        throw new MessageDeliveryException(message, "Unauthorized STOMP frame");
    }
}
