package bureau;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Caddy checks this session before attaching the separate API bearer token.
@Component
@Order(-110)
class BrowserSession extends OncePerRequestFilter {
    private final Path login;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private long blockedUntil;
    private int failures;

    BrowserSession(@Value("${bureau.db:.bureau/bureau.db}") Path database) {
        login = database.resolveSibling("login.conf");
    }

    // Serialize password checks so parallel requests cannot bypass the third failure.
    // Return -1 on success, 0 for a mismatch or the remaining lockout in seconds.
    synchronized long check(String password, String credential, java.util.function.LongSupplier clock) {
        if (failures == 3) {
            long left = blockedUntil - clock.getAsLong();
            if (left > 0) return Math.ceilDiv(left, TimeUnit.SECONDS.toNanos(1));
            failures = 0;
        }
        if (password != null && !password.isEmpty()
                && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72
                && credential.startsWith("Alex ") && encoder.matches(password, credential.substring(5).strip())) {
            failures = 0;
            return -1;
        }
        if (++failures < 3) return 0;
        blockedUntil = clock.getAsLong() + TimeUnit.MINUTES.toNanos(1);
        return 60;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                    FilterChain chain) throws IOException, ServletException {
        String path = req.getServletPath();
        if (!path.equals("/cli/session") && !path.equals("/cli/logout") && !path.equals("/cli/verify")) {
            chain.doFilter(req, res);
            return;
        }
        res.setHeader("Cache-Control", "no-store");
        var session = req.getSession(false);
        if (path.equals("/cli/verify")) {
            if (session != null && Files.isRegularFile(login)
                    && Files.readString(login).equals(session.getAttribute("credential"))) {
                res.setStatus(204);
            } else if ("/cli".equals(req.getHeader("X-Forwarded-Uri"))
                    || "/cli/".equals(req.getHeader("X-Forwarded-Uri"))) {
                res.setStatus(303);
                res.setHeader("Location", "/cli/login");
            } else {
                res.setStatus(401);
            }
            return;
        }
        if (!"POST".equals(req.getMethod()) || !"https://bureau.alexander.fish".equals(req.getHeader("Origin"))) {
            res.setStatus(403);
            return;
        }
        if (path.equals("/cli/logout")) {
            if (session != null) session.invalidate();
            res.setStatus(204);
            return;
        }
        if (req.getQueryString() != null || !Files.isRegularFile(login)) {
            res.setStatus(403);
            return;
        }
        String credential = Files.readString(login);
        long retry = check(req.getParameter("password"), credential, System::nanoTime);
        if (retry >= 0) {
            if (retry > 0) res.setHeader("Retry-After", Long.toString(retry));
            res.setStatus(retry > 0 ? 429 : 401);
            return;
        }
        if (session != null) session.invalidate();
        req.getSession().setAttribute("credential", credential);
        res.setStatus(204);
    }
}
