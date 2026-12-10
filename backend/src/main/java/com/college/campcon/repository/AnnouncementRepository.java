package com.college.campcon.repository;

import com.college.campcon.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    @EntityGraph(attributePaths = {"author"})
    Page<Announcement> findAllByOrderByPinnedDescCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    Page<Announcement> findByCategoryIgnoreCaseOrderByPinnedDescCreatedAtDesc(String category, Pageable pageable);
}
