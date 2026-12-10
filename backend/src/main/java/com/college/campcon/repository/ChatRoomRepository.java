package com.college.campcon.repository;

import com.college.campcon.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, UUID> {

    @Query("""
            SELECT r FROM ChatRoom r
            WHERE r.type = com.college.campcon.entity.RoomType.DIRECT
              AND EXISTS (
                SELECT 1 FROM ChatRoomMember m1
                WHERE m1.chatRoom = r AND m1.user.id = :userId1
              )
              AND EXISTS (
                SELECT 1 FROM ChatRoomMember m2
                WHERE m2.chatRoom = r AND m2.user.id = :userId2
              )
            ORDER BY r.createdAt ASC
            """)
    List<ChatRoom> findDirectRoomsBetweenUsers(@Param("userId1") UUID userId1, @Param("userId2") UUID userId2);

    @Query("""
            SELECT r FROM ChatRoom r
            WHERE r.type = com.college.campcon.entity.RoomType.GROUP
              AND r.isPublic = true
              AND NOT EXISTS (
                SELECT 1 FROM ChatRoomMember m
                WHERE m.chatRoom = r AND m.user.id = :userId
              )
            ORDER BY r.createdAt DESC
            """)
    List<ChatRoom> findDiscoverablePublicGroups(@Param("userId") UUID userId);
}
