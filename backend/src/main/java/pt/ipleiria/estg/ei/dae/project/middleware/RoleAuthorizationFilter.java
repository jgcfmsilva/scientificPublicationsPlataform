package pt.ipleiria.estg.ei.dae.project.middleware;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;

@Provider
@Priority(Priorities.AUTHORIZATION)
public class RoleAuthorizationFilter implements ContainerRequestFilter {

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        Method method = resourceInfo.getResourceMethod();
        RolesAllowed rolesAllowed = method.getAnnotation(RolesAllowed.class);

        if (rolesAllowed == null) {
            rolesAllowed = resourceInfo.getResourceClass().getAnnotation(RolesAllowed.class);
        }

        if (rolesAllowed == null) {
            return;
        }

        String userRole = (String) requestContext.getProperty("role");
        if (userRole == null) {
            abort(requestContext, Response.Status.UNAUTHORIZED, "User role not found or token not processed");
            return;
        }

        boolean authorized = Arrays.stream(rolesAllowed.value()).anyMatch(r -> r.equalsIgnoreCase(userRole));

        if (!authorized) {
            abort(requestContext, Response.Status.FORBIDDEN, "Access denied for role: " + userRole);
        }
    }

    private void abort(ContainerRequestContext ctx, Response.Status status, String msg) {
        ctx.abortWith(Response.status(status)
                .entity(new ErrorResponseDTO(msg))
                .type(MediaType.APPLICATION_JSON)
                .build());
    }
}
