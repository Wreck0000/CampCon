package com.college.campcon.repository;

import com.college.campcon.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    @EntityGraph(attributePaths = {"sender"})
    Page<Message> findByChatRoomIdOrderByCreatedAtDesc(UUID chatRoomId, Pageable pageable);

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.chatRoom.id IN :roomIds
              AND m.createdAt = (
                SELECT MAX(m2.createdAt) FROM Message m2 WHERE m2.chatRoom.id = m.chatRoom.id
              )
            """)
    List<Message> findLatestMessagesByRoomIds(@Param("roomIds") Collection<UUID> roomIds);
}
