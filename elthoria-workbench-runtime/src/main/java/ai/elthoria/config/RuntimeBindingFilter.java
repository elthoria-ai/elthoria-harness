package ai.elthoria.config;

import ai.elthoria.mcp.PlayConnectionMcpTools;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Enumeration;
import java.util.regex.Pattern;

/** Optional same-process correlation guard, NOT authentication or a player authorization grant. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public final class RuntimeBindingFilter extends OncePerRequestFilter {
    public static final String HEADER = "X-Elthoria-Runtime-Id";
    private static final Pattern UUID_TEXT = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private final ObjectProvider<PlayConnectionMcpTools> connections;

    public RuntimeBindingFilter(ObjectProvider<PlayConnectionMcpTools> connections) {
        this.connections = connections;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Match the MVC path too (decoded and with matrix parameters removed), so an
        // encoded spelling cannot bypass correlation while still reaching the domain handler.
        String path = new UrlPathHelper().getPathWithinApplication(request);
        return !domain(path, "/api/tactical-boards") && !domain(path, "/api/world-sim");
    }

    private static boolean domain(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Enumeration<String> values = request.getHeaders(HEADER);
        if (values == null || !values.hasMoreElements()) {
            chain.doFilter(request, response); // Legacy local callers remain unchanged.
            return;
        }
        String expected = values.nextElement();
        if (values.hasMoreElements() || expected == null || expected.length() != 36
                || !UUID_TEXT.matcher(expected).matches()) {
            reject(response, 400, "invalid_runtime_id", "Invalid runtime correlation header");
            return;
        }
        final PlayConnectionMcpTools tools;
        try {
            tools = connections.getIfAvailable();
        } catch (BeansException unavailable) {
            reject(response, 503, "runtime_unavailable", "Runtime identity unavailable");
            return;
        }
        if (tools == null || tools.runtimeId() == null) {
            reject(response, 503, "runtime_unavailable", "Runtime identity unavailable");
        } else if (!expected.equals(tools.runtimeId())) {
            // Before the controller or its raw command body decoder can run (including port reuse).
            reject(response, 409, "runtime_changed", "The attached runtime has changed");
        } else {
            chain.doFilter(request, response);
        }
    }

    private static void reject(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        // Only the fixed strings above are serialized; no request/bean diagnostics are exposed.
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
