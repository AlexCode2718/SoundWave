package com.soundwave.web.api;

import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.server.VaadinSession;
import org.springframework.stereotype.Component;

/** Поставщик JWT-токена текущей сессии для request-интерцептора API-клиента. */
@Component
public class SessionTokenProvider {

    public String getCurrentToken() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return null;
        }
        return (String) session.getAttribute(WebAuthService.TOKEN_ATTRIBUTE);
    }
}
