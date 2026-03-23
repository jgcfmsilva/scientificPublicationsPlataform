package pt.ipleiria.estg.ei.dae.project.middleware;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserActivityBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;

import java.io.IOException;
import java.time.LocalDateTime;

@Provider
@Priority(Priorities.USER)
public class UserActivityFilter implements ContainerResponseFilter {

    @Inject
    private UserActivityBean userActivityBean;

    @Inject
    private UserBean userBean;

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        if (responseContext.getStatus() >= 400) {
            return;
        }
        String username = (String) requestContext.getProperty("username");
        if (username == null || username.isBlank()) {
            return;
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return;
        }

        String role = (String) requestContext.getProperty("role");
        boolean isAdmin = role != null && role.equalsIgnoreCase(RoleEnum.ADMIN.getValue());

        String path = requestContext.getUriInfo().getPath();
        String method = requestContext.getMethod();
        String description = buildDescription(method, path, isAdmin);
        if (description == null || description.isBlank()) {
            return;
        }
        userActivityBean.create(user, description, LocalDateTime.now());
    }

    private String buildDescription(String method, String path, boolean isAdmin) {
        String normalized = path == null ? "" : path;
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        if (normalized.startsWith("users/me/password") && "PUT".equalsIgnoreCase(method)) {
            return "mudou de password";
        }
        String avatarAction = describeAvatarUpdate(method, normalized, isAdmin);
        if (avatarAction != null) {
            return avatarAction;
        }
        if (isAdmin) {
            String adminAction = describeAdminUserManagement(method, normalized);
            if (adminAction != null) {
                return adminAction;
            }
        }
        if (normalized.startsWith("tags")) {
            return describeTagSubscription(method, normalized);
        }
        if (normalized.startsWith("publications")) {
            return describePublications(method, normalized);
        }

        return null;
    }

    private String describeAvatarUpdate(String method, String path, boolean isAdmin) {
        if (!"PUT".equalsIgnoreCase(method)) {
            return null;
        }
        String[] parts = path.split("/");
        if (parts.length == 2 && "users".equals(parts[0]) && "me".equalsIgnoreCase(parts[1])) {
            return "mudou de foto";
        }
        if (parts.length == 3 && "users".equals(parts[0]) && "avatar".equalsIgnoreCase(parts[2])) {
            if ("me".equalsIgnoreCase(parts[1])) {
                return "mudou de foto";
            }
            return isAdmin ? "alterou conta de utilizador" : "mudou de foto";
        }
        return null;
    }

    private String describeAdminUserManagement(String method, String path) {
        String[] parts = path.split("/");
        if (parts.length == 0) {
            return null;
        }
        if ("auth".equals(parts[0])) {
            if (parts.length >= 2 && "register".equalsIgnoreCase(parts[1]) && "POST".equalsIgnoreCase(method)) {
                return "criou utilizador";
            }
            return null;
        }
        if (!"users".equals(parts[0])) {
            return null;
        }
        if (parts.length == 1) {
            return "POST".equalsIgnoreCase(method) ? "criou utilizador" : null;
        }
        if ("me".equalsIgnoreCase(parts[1])) {
            return null;
        }
        if ("DELETE".equalsIgnoreCase(method)) {
            return "removeu utilizador";
        }
        if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) {
            return "alterou conta de utilizador";
        }
        return null;
    }

    private String describeTagSubscription(String method, String path) {
        if ("POST".equalsIgnoreCase(method) && path.contains("/subscribe")) {
            return "subscreveu uma tag";
        }
        return null;
    }

    private String describePublications(String method, String path) {
        String[] parts = path.split("/");
        if (parts.length >= 3) {
            String child = parts[2];
            if ("comments".equals(child) || "ratings".equals(child) || "processes".equals(child)) {
                return null;
            }
        }

        if ("POST".equalsIgnoreCase(method)) {
            if (parts.length == 1) {
                return "criou uma publicacao";
            }
            if (parts.length == 2 && ("upload".equals(parts[1]) || "text".equals(parts[1]))) {
                return "criou uma publicacao";
            }
            return null;
        }
        if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) {
            if (parts.length == 2) {
                return "editou uma publicacao";
            }
            if (parts.length == 3 && "tags".equals(parts[2])) {
                return "editou uma publicacao";
            }
            return null;
        }
        if ("DELETE".equalsIgnoreCase(method)) {
            if (parts.length == 2) {
                return "eliminou uma publicacao";
            }
        }
        return null;
    }
}
