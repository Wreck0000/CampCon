package com.college.campcon.service;

import com.college.campcon.dto.*;
import com.college.campcon.entity.*;
import com.college.campcon.exception.BadRequestException;
import com.college.campcon.exception.ConflictException;
import com.college.campcon.exception.ForbiddenException;
import com.college.campcon.exception.ResourceNotFoundException;
import com.college.campcon.repository.ChatRoomMembersRepository;
import com.college.campcon.repository.ChatRoomRepository;
import com.college.campcon.repository.MessageRepository;
import com.college.campcon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatRoomMembersRepository chatRoomMembersRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    public record DirectRoomResult(RoomResponse room, boolean created) {
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> getMyRooms(UUID currentUserId) {
        List<ChatRoomMember> myMemberships = chatRoomMembersRepository.findByUserId(currentUserId);
        if (myMemberships.isEmpty()) {
            return List.of();
        }

        List<UUID> allRoomIds = myMemberships.stream()
                .map(m -> m.getChatRoom().getId())
                .toList();

        Map<UUID, List<ChatRoomMember>> membersByRoomId = new HashMap<>();
        for (ChatRoomMember member : chatRoomMembersRepository.findByChatRoomIdIn(allRoomIds)) {
            membersByRoomId.computeIfAbsent(member.getChatRoom().getId(), k -> new ArrayList<>()).add(member);
        }

        Map<UUID, MessageResponse> latestMessageByRoomId = new HashMap<>();
        for (Message msg : messageRepository.findLatestMessagesByRoomIds(allRoomIds)) {
            UUID roomId = msg.getChatRoom().getId();
            latestMessageByRoomId.putIfAbsent(roomId, new MessageResponse(
                    msg.getId(),
                    roomId,
                    msg.getSender().getId(),
                    msg.getSender().getDisplayName(),
                    msg.getContent(),
                    msg.getCreatedAt(),
                    msg.getEditedAt()
            ));
        }

        return myMemberships.stream()
                .map(ChatRoomMember::getChatRoom)
                .map(room -> {
                    List<ChatRoomMember> roomMembers = membersByRoomId.getOrDefault(room.getId(), List.of());
                    UserSummaryResponse otherUser = null;
                    if (room.getType() == RoomType.DIRECT) {
                        otherUser = roomMembers.stream()
                                .map(ChatRoomMember::getUser)
                                .filter(u -> !u.getId().equals(currentUserId))
                                .findFirst()
                                .map(UserService::toUserSummary)
                                .orElse(null);
                    }
                    MessageResponse lastMsg = latestMessageByRoomId.get(room.getId());
                    return new RoomResponse(
                            room.getId(),
                            room.getName(),
                            room.getDescription(),
                            room.getType(),
                            room.isPublic(),
                            roomMembers.size(),
                            lastMsg,
                            otherUser,
                            room.getCreatedAt()
                    );
                })
                .sorted(Comparator.comparing(
                        (RoomResponse r) -> r.lastMessage() != null ? r.lastMessage().createdAt() : r.createdAt(),
                        Comparator.reverseOrder()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> discoverPublicGroups(UUID currentUserId) {
        List<ChatRoom> publicGroups = chatRoomRepository.findDiscoverablePublicGroups(currentUserId);
        if (publicGroups.isEmpty()) {
            return List.of();
        }

        List<UUID> roomIds = publicGroups.stream().map(ChatRoom::getId).toList();
        Map<UUID, Integer> memberCountByRoomId = new HashMap<>();
        for (ChatRoomMember member : chatRoomMembersRepository.findByChatRoomIdIn(roomIds)) {
            memberCountByRoomId.merge(member.getChatRoom().getId(), 1, Integer::sum);
        }

        return publicGroups.stream()
                .map(room -> new RoomResponse(
                        room.getId(),
                        room.getName(),
                        room.getDescription(),
                        room.getType(),
                        room.isPublic(),
                        memberCountByRoomId.getOrDefault(room.getId(), 0),
                        null,
                        null,
                        room.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public RoomResponse joinPublicGroup(UUID currentUserId, UUID roomId) {
        ChatRoom room = findGroupRoomOrThrow(roomId);
        if (!room.isPublic()) {
            throw new ForbiddenException("This group is private; an admin must add you");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (chatRoomMembersRepository.existsByChatRoomIdAndUserId(roomId, currentUserId)) {
            throw new ConflictException("You are already a member of this group");
        }

        chatRoomMembersRepository.save(ChatRoomMember.builder()
                .chatRoom(room)
                .user(user)
                .role(MemberRole.MEMBER)
                .build());

        int count = chatRoomMembersRepository.findByChatRoomIdOrderByJoinedAtAsc(roomId).size();
        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getDescription(),
                room.getType(),
                room.isPublic(),
                count,
                null,
                null,
                room.getCreatedAt()
        );
    }

    @Transactional
    public DirectRoomResult createOrGetDirectRoom(UUID currentUserId, UUID targetUserId) {
        if (currentUserId.equals(targetUserId)) {
            throw new BadRequestException("Cannot start a direct chat with yourself");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user not found"));

        Optional<ChatRoom> existing = chatRoomRepository
                .findDirectRoomsBetweenUsers(currentUserId, targetUserId)
                .stream()
                .findFirst();

        if (existing.isPresent()) {
            ChatRoom room = existing.get();
            MessageResponse lastMsg = messageRepository
                    .findLatestMessagesByRoomIds(List.of(room.getId()))
                    .stream()
                    .findFirst()
                    .map(m -> new MessageResponse(
                            m.getId(),
                            room.getId(),
                            m.getSender().getId(),
                            m.getSender().getDisplayName(),
                            m.getContent(),
                            m.getCreatedAt(),
                            m.getEditedAt()
                    ))
                    .orElse(null);
            return new DirectRoomResult(
                    toDirectRoomResponse(room, targetUser, lastMsg),
                    false
            );
        }

        ChatRoom room = chatRoomRepository.save(ChatRoom.builder()
                .name(null)
                .type(RoomType.DIRECT)
                .isPublic(false)
                .build());

        chatRoomMembersRepository.saveAll(List.of(
                ChatRoomMember.builder()
                        .chatRoom(room)
                        .user(currentUser)
                        .role(MemberRole.MEMBER)
                        .build(),
                ChatRoomMember.builder()
                        .chatRoom(room)
                        .user(targetUser)
                        .role(MemberRole.MEMBER)
                        .build()
        ));

        return new DirectRoomResult(
                toDirectRoomResponse(room, targetUser, null),
                true
        );
    }

    @Transactional
    public RoomResponse createGroupRoom(UUID currentUserId, CreateGroupRoomRequest request) {
        User creator = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Set<UUID> uniqueMemberIds = new LinkedHashSet<>();
        if (request.memberIds() != null) {
            for (UUID id : request.memberIds()) {
                if (id != null && !id.equals(currentUserId)) {
                    uniqueMemberIds.add(id);
                }
            }
        }

        List<User> additionalUsers = uniqueMemberIds.isEmpty()
                ? List.of()
                : userRepository.findAllById(uniqueMemberIds);
        if (additionalUsers.size() != uniqueMemberIds.size()) {
            throw new ResourceNotFoundException("One or more specified users do not exist");
        }

        String desc = request.description() == null || request.description().isBlank()
                ? null
                : request.description().trim();
        boolean isPublic = Boolean.TRUE.equals(request.isPublic());

        ChatRoom room = chatRoomRepository.save(ChatRoom.builder()
                .name(request.name().trim())
                .description(desc)
                .type(RoomType.GROUP)
                .isPublic(isPublic)
                .build());

        List<ChatRoomMember> memberships = new ArrayList<>();
        memberships.add(ChatRoomMember.builder()
                .chatRoom(room)
                .user(creator)
                .role(MemberRole.ADMIN)
                .build());

        for (User member : additionalUsers) {
            memberships.add(ChatRoomMember.builder()
                    .chatRoom(room)
                    .user(member)
                    .role(MemberRole.MEMBER)
                    .build());
        }
        chatRoomMembersRepository.saveAll(memberships);

        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getDescription(),
                room.getType(),
                room.isPublic(),
                memberships.size(),
                null,
                null,
                room.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public RoomDetailResponse getRoomDetails(UUID currentUserId, UUID roomId) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        if (!chatRoomMembersRepository.existsByChatRoomIdAndUserId(roomId, currentUserId)) {
            throw new ForbiddenException("You are not a member of this room");
        }

        List<RoomMemberResponse> members = chatRoomMembersRepository.findByChatRoomIdOrderByJoinedAtAsc(roomId)
                .stream()
                .map(this::toRoomMemberResponse)
                .toList();

        return new RoomDetailResponse(
                room.getId(),
                room.getName(),
                room.getDescription(),
                room.getType(),
                room.isPublic(),
                room.getCreatedAt(),
                members
        );
    }

    @Transactional
    public RoomMemberResponse addMember(UUID currentUserId, UUID roomId, UUID targetUserId) {
        ChatRoom room = findGroupRoomOrThrow(roomId);
        requireAdmin(roomId, currentUserId, "Only room admins can add members");

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (chatRoomMembersRepository.existsByChatRoomIdAndUserId(roomId, targetUserId)) {
            throw new ConflictException("User is already a member of this room");
        }

        ChatRoomMember saved = chatRoomMembersRepository.save(ChatRoomMember.builder()
                .chatRoom(room)
                .user(targetUser)
                .role(MemberRole.MEMBER)
                .build());

        return toRoomMemberResponse(saved);
    }

    @Transactional
    public void removeMember(UUID currentUserId, UUID roomId, UUID targetUserId) {
        findGroupRoomOrThrow(roomId);
        requireAdmin(roomId, currentUserId, "Only room admins can remove members");

        if (currentUserId.equals(targetUserId)) {
            throw new BadRequestException("Use the leave endpoint to leave the group");
        }

        ChatRoomMember targetMembership = chatRoomMembersRepository.findByChatRoomIdAndUserId(roomId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user is not a member of this room"));

        chatRoomMembersRepository.delete(targetMembership);
    }

    @Transactional
    public void leaveGroup(UUID currentUserId, UUID roomId) {
        findGroupRoomOrThrow(roomId);

        ChatRoomMember membership = chatRoomMembersRepository.findByChatRoomIdAndUserId(roomId, currentUserId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this room"));

        boolean wasAdmin = membership.getRole() == MemberRole.ADMIN;
        chatRoomMembersRepository.delete(membership);
        chatRoomMembersRepository.flush();

        if (wasAdmin) {
            List<ChatRoomMember> remaining = chatRoomMembersRepository.findByChatRoomIdOrderByJoinedAtAsc(roomId);
            boolean hasAnotherAdmin = remaining.stream().anyMatch(m -> m.getRole() == MemberRole.ADMIN);
            if (!remaining.isEmpty() && !hasAnotherAdmin) {
                ChatRoomMember nextAdmin = remaining.getFirst();
                nextAdmin.setRole(MemberRole.ADMIN);
                chatRoomMembersRepository.save(nextAdmin);
            }
        }
    }

    private ChatRoom findGroupRoomOrThrow(UUID roomId) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        if (room.getType() != RoomType.GROUP) {
            throw new BadRequestException("Member management is only supported for GROUP rooms");
        }
        return room;
    }

    private void requireAdmin(UUID roomId, UUID userId, String forbiddenMessage) {
        ChatRoomMember member = chatRoomMembersRepository.findByChatRoomIdAndUserId(roomId, userId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this room"));
        if (member.getRole() != MemberRole.ADMIN) {
            throw new ForbiddenException(forbiddenMessage);
        }
    }

    private RoomResponse toDirectRoomResponse(ChatRoom room, User otherUser, MessageResponse lastMsg) {
        return new RoomResponse(
                room.getId(),
                null,
                null,
                RoomType.DIRECT,
                false,
                2,
                lastMsg,
                UserService.toUserSummary(otherUser),
                room.getCreatedAt()
        );
    }

    private RoomMemberResponse toRoomMemberResponse(ChatRoomMember m) {
        User u = m.getUser();
        return new RoomMemberResponse(
                u.getId(),
                u.getDisplayName(),
                u.getEmail(),
                u.getRole() != null ? u.getRole() : UserRole.STUDENT,
                m.getRole(),
                m.getJoinedAt()
        );
    }
}
