package com.college.campcon.repository;

import com.college.campcon.entity.NewsPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NewsPostRepository extends JpaRepository<NewsPost, UUID> {
    @EntityGraph(attributePaths = {"author"})
    Page<NewsPost> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    Page<NewsPost> findByTagIgnoreCaseOrderByCreatedAtDesc(String tag, Pageable pageable);
}
