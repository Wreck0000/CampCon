package com.college.campcon.service;

import com.college.campcon.dto.UserResponse;
import com.college.campcon.dto.UserSummaryResponse;
import com.college.campcon.entity.User;
import com.college.campcon.entity.UserRole;
import com.college.campcon.exception.ResourceNotFoundException;
import com.college.campcon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AuthService.toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserSummaryResponse> searchUsers(UUID currentUserId, String search) {
        String query = search == null ? "" : search.trim();
        return userRepository.searchUsers(currentUserId, query).stream()
                .map(UserService::toUserSummary)
                .toList();
    }

    public static UserSummaryResponse toUserSummary(User u) {
        return new UserSummaryResponse(
                u.getId(),
                u.getEmail(),
                u.getDisplayName(),
                u.getRole() != null ? u.getRole() : UserRole.STUDENT,
                u.getBranch(),
                u.getSemester()
        );
    }
}
