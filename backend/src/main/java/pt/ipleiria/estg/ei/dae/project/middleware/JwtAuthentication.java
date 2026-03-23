package pt.ipleiria.estg.ei.dae.project.middleware;

import java.io.IOException;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;

import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthentication implements ContainerRequestFilter {

    @Inject
    private JwtToken jwtToken;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        String path = requestContext.getUriInfo().getPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (path.startsWith("auth/login") ||
                path.startsWith("auth/forgot-password") || path.startsWith("auth/reset-password") ||
                path.startsWith("auth/validate") || path.startsWith("openapi.json") ||
                path.startsWith("openapi/")) {
            return;
        }
        if ("GET".equalsIgnoreCase(requestContext.getMethod())
                && path.startsWith("users/")
                && path.contains("/avatar/")) {
            return;
        }

        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            abort(requestContext, Response.Status.UNAUTHORIZED, "Missing or invalid Authorization header");
            return;
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        if (jwtToken.isTokenInvalid(token)) {
            abort(requestContext, Response.Status.UNAUTHORIZED, "Invalid or expired token");
            return;
        }

        requestContext.setProperty("username", jwtToken.getUsername(token));
        requestContext.setProperty("role", jwtToken.getRole(token));
    }

    private void abort(ContainerRequestContext ctx, Response.Status status, String msg) {
        ctx.abortWith(Response.status(status)
                .entity(new ErrorResponseDTO(msg))
                .type(MediaType.APPLICATION_JSON)
                .build());
    }
}
