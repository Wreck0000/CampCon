package com.college.campcon.security;

import com.college.campcon.entity.User;
import com.college.campcon.entity.UserRole;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String displayName;
    private final UserRole role;
    private final String password;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(UUID id, String email, String displayName, UserRole role, String password) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.role = role != null ? role : UserRole.STUDENT;
        this.password = password;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
    }

    public static UserPrincipal from(User user) {
        return new UserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole(),
                user.getPasswordHash()
        );
    }

    @Override
    public String getUsername() {
        return id.toString();
    }
}
