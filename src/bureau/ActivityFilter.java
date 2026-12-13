package bureau;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// The default servlet filter order places this after Spring Security.
@Component
class ActivityFilter extends OncePerRequestFilter {
    private static final Pattern CHAT = Pattern.compile(
        "/api/v1/chats/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final Activity activity;

    ActivityFilter(Activity activity) {
        this.activity = activity;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var user = request.getUserPrincipal();
        String path = request.getServletPath();
        if (user == null || !"POST".equals(request.getMethod()) || !CHAT.matcher(path).matches()) {
            chain.doFilter(request, response);
            return;
        }

        var id = activity.start(user.getName(), path);
        boolean success = false;
        try {
            response.setHeader("X-Request-Id", id.toString());
            chain.doFilter(request, response);
            success = response.getStatus() / 100 == 2;
        } finally {
            activity.finish(id, success);
        }
    }
}
