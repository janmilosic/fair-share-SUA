package si.feri.fairshare.expense.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Preveri JWT žeton v glavi "Authorization: Bearer <žeton>" na vsakem zahtevku.
 * Žeton izda User Service, vse storitve si delijo isti JWT_SECRET (HS256).
 * Če je žeton veljaven, shrani ID uporabnika (sub) in žeton v atribute zahtevka.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_USER_NAME = "userName";
    public static final String ATTR_TOKEN = "token";

    private final SecretKey key;

    public JwtFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Poti, ki ne zahtevajo žetona. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())   // CORS preflight
                || path.startsWith("/health")
                || path.startsWith("/actuator")
                || path.startsWith("/openapi")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            unauthorized(response, "TOKEN_MISSING", "Manjka žeton za avtentikacijo");
            return;
        }

        String token = header.substring(7).trim();
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            request.setAttribute(ATTR_USER_ID, claims.getSubject());
            request.setAttribute(ATTR_USER_NAME, claims.get("name", String.class));
            request.setAttribute(ATTR_TOKEN, token);

            chain.doFilter(request, response);
        } catch (ExpiredJwtException e) {
            unauthorized(response, "TOKEN_EXPIRED", "Seja je potekla, prijavi se znova");
        } catch (JwtException | IllegalArgumentException e) {
            unauthorized(response, "TOKEN_INVALID", "Neveljaven žeton");
        }
    }

    private void unauthorized(HttpServletResponse response, String code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"error\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}