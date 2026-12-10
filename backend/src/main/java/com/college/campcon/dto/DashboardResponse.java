package com.college.campcon.dto;

import java.util.List;

public record DashboardResponse(
        UserResponse user,
        long announcementCount,
        long assignmentCount,
        long newsCount,
        long directRoomCount,
        long groupRoomCount,
        List<AnnouncementResponse> recentAnnouncements,
        List<AssignmentResponse> upcomingAssignments,
        List<NewsResponse> latestNews
) {
}
