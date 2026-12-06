package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.UserRequest;
import com.joyfe.flashbid.dto.UserResponse;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.model.UserRole;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class UserMapper {

    public User toNewModel(UserRequest request) {
        // TODO: Hashear password con BCrypt cuando integremos Spring Security.
        return new User(
                request.username(),
                request.email(),
                request.password(),
                UserRole.USER,
                request.bio(),
                request.avatarUrl(),
                true,
                LocalDateTime.now()
        );
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getBio(),
                user.getAvatarUrl(),
                user.isActive(),
                user.getBalance(),
                user.getReservedBalance(),
                user.getCreatedAt()
        );
    }
}
