package com.college.campcon.repository;

import com.college.campcon.entity.Assignment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    @EntityGraph(attributePaths = {"createdBy"})
    Page<Assignment> findAllByOrderByDueDateAscCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"createdBy"})
    Page<Assignment> findBySubjectIgnoreCaseOrderByDueDateAscCreatedAtDesc(String subject, Pageable pageable);
}
