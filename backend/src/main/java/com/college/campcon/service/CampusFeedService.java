package com.college.campcon.service;

import com.college.campcon.dto.*;
import com.college.campcon.entity.*;
import com.college.campcon.exception.ForbiddenException;
import com.college.campcon.exception.ResourceNotFoundException;
import com.college.campcon.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CampusFeedService {

    private final AnnouncementRepository announcementRepository;
    private final AssignmentRepository assignmentRepository;
    private final NewsPostRepository newsPostRepository;
    private final UserRepository userRepository;
    private final ChatRoomMembersRepository chatRoomMembersRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional(readOnly = true)
    public Page<AnnouncementResponse> listAnnouncements(String category, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), clampSize(size));
        Page<Announcement> results = (category != null && !category.isBlank())
                ? announcementRepository.findByCategoryIgnoreCaseOrderByPinnedDescCreatedAtDesc(category.trim(), pageable)
                : announcementRepository.findAllByOrderByPinnedDescCreatedAtDesc(pageable);
        return results.map(this::toAnnouncementResponse);
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(UUID userId, CreateAnnouncementRequest request) {
        User author = requireTeacherOrAdmin(userId);
        Announcement saved = announcementRepository.save(Announcement.builder()
                .title(request.title().trim())
                .content(request.content().trim())
                .category(request.category() != null && !request.category().isBlank()
                        ? request.category().trim().toUpperCase()
                        : "GENERAL")
                .pinned(Boolean.TRUE.equals(request.pinned()))
                .author(author)
                .build());

        AnnouncementResponse response = toAnnouncementResponse(saved);
        messagingTemplate.convertAndSend("/topic/announcements", response);
        return response;
    }

    @Transactional
    public void deleteAnnouncement(UUID userId, UUID id) {
        User actor = requireTeacherOrAdmin(userId);
        Announcement item = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        if (actor.getRole() != UserRole.ADMIN && !item.getAuthor().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the author or an admin can delete this announcement");
        }
        announcementRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public Page<AssignmentResponse> listAssignments(String subject, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), clampSize(size));
        Page<Assignment> results = (subject != null && !subject.isBlank())
                ? assignmentRepository.findBySubjectIgnoreCaseOrderByDueDateAscCreatedAtDesc(subject.trim(), pageable)
                : assignmentRepository.findAllByOrderByDueDateAscCreatedAtDesc(pageable);
        return results.map(this::toAssignmentResponse);
    }

    @Transactional
    public AssignmentResponse createAssignment(UUID userId, CreateAssignmentRequest request) {
        User creator = requireTeacherOrAdmin(userId);
        Assignment saved = assignmentRepository.save(Assignment.builder()
                .title(request.title().trim())
                .description(request.description().trim())
                .subject(request.subject().trim())
                .dueDate(request.dueDate())
                .maxMarks(request.maxMarks())
                .attachmentUrl(request.attachmentUrl() != null && !request.attachmentUrl().isBlank()
                        ? request.attachmentUrl().trim()
                        : null)
                .createdBy(creator)
                .build());

        AssignmentResponse response = toAssignmentResponse(saved);
        messagingTemplate.convertAndSend("/topic/assignments", response);
        return response;
    }

    @Transactional
    public void deleteAssignment(UUID userId, UUID id) {
        User actor = requireTeacherOrAdmin(userId);
        Assignment item = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        if (actor.getRole() != UserRole.ADMIN && !item.getCreatedBy().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the creator or an admin can delete this assignment");
        }
        assignmentRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public Page<NewsResponse> listNews(String tag, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), clampSize(size));
        Page<NewsPost> results = (tag != null && !tag.isBlank())
                ? newsPostRepository.findByTagIgnoreCaseOrderByCreatedAtDesc(tag.trim(), pageable)
                : newsPostRepository.findAllByOrderByCreatedAtDesc(pageable);
        return results.map(this::toNewsResponse);
    }

    @Transactional
    public NewsResponse createNews(UUID userId, CreateNewsRequest request) {
        User author = requireTeacherOrAdmin(userId);
        NewsPost saved = newsPostRepository.save(NewsPost.builder()
                .title(request.title().trim())
                .summary(request.summary() != null && !request.summary().isBlank()
                        ? request.summary().trim()
                        : null)
                .content(request.content().trim())
                .tag(request.tag() != null && !request.tag().isBlank()
                        ? request.tag().trim().toUpperCase()
                        : "CAMPUS")
                .author(author)
                .build());

        NewsResponse response = toNewsResponse(saved);
        messagingTemplate.convertAndSend("/topic/news", response);
        return response;
    }

    @Transactional
    public void deleteNews(UUID userId, UUID id) {
        User actor = requireTeacherOrAdmin(userId);
        NewsPost item = newsPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News post not found"));
        if (actor.getRole() != UserRole.ADMIN && !item.getAuthor().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the author or an admin can delete this news post");
        }
        newsPostRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<ChatRoomMember> memberships = chatRoomMembersRepository.findByUserId(userId);
        long directCount = memberships.stream()
                .filter(m -> m.getChatRoom().getType() == RoomType.DIRECT)
                .count();
        long groupCount = memberships.stream()
                .filter(m -> m.getChatRoom().getType() == RoomType.GROUP)
                .count();

        List<AnnouncementResponse> recentAnnouncements = announcementRepository
                .findAllByOrderByPinnedDescCreatedAtDesc(PageRequest.of(0, 3))
                .map(this::toAnnouncementResponse)
                .getContent();

        List<AssignmentResponse> upcomingAssignments = assignmentRepository
                .findAllByOrderByDueDateAscCreatedAtDesc(PageRequest.of(0, 3))
                .map(this::toAssignmentResponse)
                .getContent();

        List<NewsResponse> latestNews = newsPostRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(0, 3))
                .map(this::toNewsResponse)
                .getContent();

        return new DashboardResponse(
                AuthService.toUserResponse(user),
                announcementRepository.count(),
                assignmentRepository.count(),
                newsPostRepository.count(),
                directCount,
                groupCount,
                recentAnnouncements,
                upcomingAssignments,
                latestNews
        );
    }

    private User requireTeacherOrAdmin(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserRole role = user.getRole() != null ? user.getRole() : UserRole.STUDENT;
        if (role != UserRole.TEACHER && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only teachers or admins can publish or delete college feed items");
        }
        return user;
    }

    private int clampSize(int size) {
        return Math.min(Math.max(size, 1), 50);
    }

    private AnnouncementResponse toAnnouncementResponse(Announcement a) {
        User author = a.getAuthor();
        return new AnnouncementResponse(
                a.getId(),
                a.getTitle(),
                a.getContent(),
                a.getCategory(),
                a.isPinned(),
                author.getId(),
                author.getDisplayName(),
                author.getRole() != null ? author.getRole() : UserRole.TEACHER,
                a.getCreatedAt()
        );
    }

    private AssignmentResponse toAssignmentResponse(Assignment a) {
        User creator = a.getCreatedBy();
        return new AssignmentResponse(
                a.getId(),
                a.getTitle(),
                a.getDescription(),
                a.getSubject(),
                a.getDueDate(),
                a.getMaxMarks(),
                a.getAttachmentUrl(),
                creator.getId(),
                creator.getDisplayName(),
                a.getCreatedAt()
        );
    }

    private NewsResponse toNewsResponse(NewsPost n) {
        User author = n.getAuthor();
        return new NewsResponse(
                n.getId(),
                n.getTitle(),
                n.getSummary(),
                n.getContent(),
                n.getTag(),
                author.getId(),
                author.getDisplayName(),
                n.getCreatedAt()
        );
    }
}
