package visiteuse.example.visiteuse.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path   = request.getRequestURI();
        String method = request.getMethod();
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Headers", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        System.out.println("[JwtFilter] " + method + " " + path);

        if ("OPTIONS".equalsIgnoreCase(method)) {
            System.out.println("[JwtFilter] OPTIONS preflight → pass");
            filterChain.doFilter(request, response);
            return;
        }

        if (isPublicPath(path)) {
            System.out.println("[JwtFilter] PUBLIC path → pass without token: " + path);
            filterChain.doFilter(request, response);
            return;
        }

        System.out.println("[JwtFilter] PROTECTED path: " + path);

        String authHeader = request.getHeader("Authorization");
        System.out.println("[JwtFilter] Authorization header: " + authHeader);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            System.out.println("[JwtFilter] ⚠️ No Bearer token → letting Spring Security decide");
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        System.out.println("[JwtFilter] Token (first 30 chars): " + token.substring(0, Math.min(30, token.length())) + "...");

        if (!jwtUtil.validateToken(token)) {
            System.out.println("[JwtFilter] ❌ Token INVALID → 401");
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token invalide");
            return;
        }

        String email = jwtUtil.extractEmail(token);
        String role  = jwtUtil.extractRole(token);

        System.out.println("[JwtFilter] ✅ Token valid | Email: " + email + " | Role: " + role);

        if (email == null || role == null || role.isBlank()) {
            System.out.println("[JwtFilter] ❌ Email or Role missing → 403");
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token invalide (email/role manquant)");
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        email,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        System.out.println("[JwtFilter] ✅ Authentication set for: " + email);
        filterChain.doFilter(request, response);
    }

    private boolean isPublicPath(String path) {
        boolean isPublic = path.equals("/test")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/init-admin")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/reset-password")
                || path.equals("/api/auth/google")
                || path.startsWith("/api/notifications")
                || path.equals("/api/images/upload")
                || path.equals("/api/images/upload/manual")
                || path.startsWith("/api/pi/")
                || path.equals("/api/images/upload")
                || path.equals("/api/images/upload/manual")
                || path.startsWith("/api/images/pending/")
                || path.startsWith("/api/images/session/")
                || path.startsWith("/api/images/deleted/")
                || path.equals("/api/pi/session-active");

        if (isPublic) {
            System.out.println("[JwtFilter] isPublicPath=true for: " + path);
        } else {
            System.out.println("[JwtFilter] isPublicPath=false for: " + path);
        }
        return isPublic;
    }
}