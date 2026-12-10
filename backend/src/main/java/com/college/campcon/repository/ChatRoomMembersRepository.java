package com.college.campcon.repository;

import com.college.campcon.entity.ChatRoomMember;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatRoomMembersRepository extends JpaRepository<ChatRoomMember, UUID> {
    boolean existsByChatRoomIdAndUserId(UUID chatRoomId, UUID userId);

    @EntityGraph(attributePaths = {"chatRoom"})
    List<ChatRoomMember> findByUserId(UUID userId);

    Optional<ChatRoomMember> findByChatRoomIdAndUserId(UUID chatRoomId, UUID userId);

    @EntityGraph(attributePaths = {"user"})
    List<ChatRoomMember> findByChatRoomIdOrderByJoinedAtAsc(UUID chatRoomId);

    @EntityGraph(attributePaths = {"user", "chatRoom"})
    List<ChatRoomMember> findByChatRoomIdIn(Collection<UUID> chatRoomIds);
}
