package com.college.campcon.repository;

import com.college.campcon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("""
            SELECT u FROM User u
            WHERE u.id <> :currentUserId
              AND (
                :search IS NULL OR :search = ''
                OR LOWER(u.displayName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            ORDER BY u.displayName ASC
            """)
    List<User> searchUsers(@Param("currentUserId") UUID currentUserId, @Param("search") String search);
}
