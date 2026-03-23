package pt.ipleiria.estg.ei.dae.project.providers;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class CorsServletFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }

        String origin = httpRequest.getHeader("Origin");
        String allowedOrigin = CorsConfig.resolveAllowedOrigin(origin);
        String requestHeaders = httpRequest.getHeader("Access-Control-Request-Headers");

        if (allowedOrigin != null) {
            httpResponse.setHeader("Access-Control-Allow-Origin", allowedOrigin);
            httpResponse.setHeader("Access-Control-Allow-Methods", CorsConfig.allowedMethods());
            httpResponse.setHeader("Access-Control-Allow-Headers", CorsConfig.allowedHeaders(requestHeaders));
            httpResponse.setHeader("Vary", "Origin");
            if (CorsConfig.allowCredentials()) {
                httpResponse.setHeader("Access-Control-Allow-Credentials", "true");
            }
        }

        if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
            httpResponse.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }

        chain.doFilter(request, response);
    }
}
