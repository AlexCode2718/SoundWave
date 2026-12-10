package com.soundwave.web.security;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.dto.ApiDtos.AuthResponse;
import com.soundwave.web.api.dto.ApiDtos.RegisterRequest;
import com.soundwave.web.api.dto.ApiDtos.UpdateProfileRequest;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.vaadin.flow.server.VaadinSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WebAuthService {

    public static final String TOKEN_ATTRIBUTE = "soundwave_token";
    public static final String USER_ATTRIBUTE = "soundwave_user";

    private final ApiClient apiClient;

    public UserDto login(String login, String password) {
        AuthResponse response = apiClient.login(new com.soundwave.web.api.dto.ApiDtos.LoginRequest(login, password));
        saveSession(response);
        return response.user();
    }

    public UserDto register(String username, String email, String password, String displayName) {
        AuthResponse response = apiClient.register(new RegisterRequest(username, email, password, displayName));
        saveSession(response);
        return response.user();
    }

    public UserDto updateProfile(String displayName, String avatarUrl) {
        UserDto updated = apiClient.updateProfile(new UpdateProfileRequest(displayName, avatarUrl));
        saveUser(updated);
        return updated;
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(TOKEN_ATTRIBUTE, null);
            session.setAttribute(USER_ATTRIBUTE, null);
        }
    }

    public String getToken() {
        VaadinSession session = VaadinSession.getCurrent();
        return session == null ? null : (String) session.getAttribute(TOKEN_ATTRIBUTE);
    }

    public UserDto getUser() {
        VaadinSession session = VaadinSession.getCurrent();
        return session == null ? null : (UserDto) session.getAttribute(USER_ATTRIBUTE);
    }

    public boolean isAuthenticated() {
        return getToken() != null;
    }

    public boolean isAdmin() {
        UserDto user = getUser();
        return user != null && "ADMIN".equals(user.role());
    }

    private void saveSession(AuthResponse response) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(TOKEN_ATTRIBUTE, response.token());
            session.setAttribute(USER_ATTRIBUTE, response.user());
        }
    }

    private void saveUser(UserDto user) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(USER_ATTRIBUTE, user);
        }
    }
}
