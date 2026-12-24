package pt.isec.pd.quizarena.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import pt.isec.pd.quizarena.events.EventBroadcaster;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

// Security errors happen in filters, before any controller, so GlobalExceptionHandler
// never sees them. This class writes the same ApiError JSON for 401 and 403.
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final EventBroadcaster events;

    @Autowired
    public SecurityErrorHandler(EventBroadcaster events) {
        this.events = events;
    }

    // 401: no token, invalid/expired token, or wrong HTTP Basic credentials
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        // Wrong HTTP Basic login never reaches AuthService, so its event is sent here
        if (request.getRequestURI().endsWith("/auth/login")) {
            String reason = ex instanceof DisabledException ? "User blocked" : "Wrong email or password";
            events.broadcast("AUTH_LOGIN", basicAuthEmail(request), "FAILURE", reason);
        }

        if (ex instanceof DisabledException) {
            writeError(response, HttpStatus.FORBIDDEN, "USER_BLOCKED",
                    "User account has been blocked by an administrator.");
        } else if (request.getRequestURI().endsWith("/auth/login")) {
            writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Wrong email or password.");
        } else {
            writeError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Missing, invalid or expired token.");
        }
    }

    // 403: authenticated, but not allowed to access the resource
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        if (request.getRequestURI().contains("/api/v1/admin/")) {
            writeError(response, HttpStatus.FORBIDDEN, "ADMIN_ROLE_REQUIRED",
                    "Only administrators can access this resource.");
        } else {
            writeError(response, HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have permission to access this resource.");
        }
    }

    // "Authorization: Basic base64(email:password)" -> email
    private String basicAuthEmail(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Basic ")) {
            return null;
        }
        try {
            String decoded = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
            int colon = decoded.indexOf(':');
            return colon > 0 ? decoded.substring(0, colon).toLowerCase().trim() : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status,
                            String code, String message) throws IOException {
        String requestId = "req-" + UUID.randomUUID().toString().substring(0, 8);
        String json = "{\"code\":\"" + code + "\","
                + "\"message\":\"" + message + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"details\":[]}";

        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json);
    }
}
