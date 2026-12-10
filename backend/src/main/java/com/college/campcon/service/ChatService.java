package com.college.campcon.service;

import com.college.campcon.dto.MessageResponse;
import com.college.campcon.entity.ChatRoom;
import com.college.campcon.entity.Message;
import com.college.campcon.entity.User;
import com.college.campcon.exception.BadRequestException;
import com.college.campcon.exception.ForbiddenException;
import com.college.campcon.exception.ResourceNotFoundException;
import com.college.campcon.repository.ChatRoomMembersRepository;
import com.college.campcon.repository.ChatRoomRepository;
import com.college.campcon.repository.MessageRepository;
import com.college.campcon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final ChatRoomMembersRepository chatRoomMembersRepository;

    @Transactional
    public MessageResponse saveMessage(UUID roomId, UUID senderId, String content) {
        if (roomId == null) {
            throw new BadRequestException("roomId is required");
        }
        if (content == null || content.isBlank()) {
            throw new BadRequestException("Message content cannot be empty");
        }

        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!chatRoomMembersRepository.existsByChatRoomIdAndUserId(room.getId(), sender.getId())) {
            throw new ForbiddenException("User is not a member of this room");
        }

        Message message = Message.builder()
                .chatRoom(room)
                .sender(sender)
                .content(content.trim())
                .build();

        Message saved = messageRepository.save(message);
        return toMessageResponse(saved, room.getId());
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> getRoomMessages(UUID currentUserId, UUID roomId, int page, int size) {
        if (!chatRoomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("Room not found");
        }
        if (!chatRoomMembersRepository.existsByChatRoomIdAndUserId(roomId, currentUserId)) {
            throw new ForbiddenException("You are not a member of this room");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        return messageRepository
                .findByChatRoomIdOrderByCreatedAtDesc(roomId, PageRequest.of(safePage, safeSize))
                .map(msg -> toMessageResponse(msg, roomId));
    }

    private MessageResponse toMessageResponse(Message msg, UUID roomId) {
        return new MessageResponse(
                msg.getId(),
                roomId,
                msg.getSender().getId(),
                msg.getSender().getDisplayName(),
                msg.getContent(),
                msg.getCreatedAt()
        );
    }
}
