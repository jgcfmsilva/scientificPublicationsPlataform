package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import org.mindrot.jbcrypt.BCrypt;
import pt.ipleiria.estg.ei.dae.project.entities.Role;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.utils.PasswordPolicy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;


@Stateless
public class UserBean {

    private static final Logger logger = Logger.getLogger(UserBean.class.getName());
    private static final long MAX_AVATAR_BYTES = 2L * 1024 * 1024;

    @PersistenceContext
    private EntityManager em;

    public User create(String username, String password, String name, String email, RoleEnum roleEnum, boolean active) {
        return create(username, password, name, email, roleEnum, active, null, true);
    }

    public User create(String username, String password, String name, String email, RoleEnum roleEnum, boolean active, String avatarUrl) {
        return create(username, password, name, email, roleEnum, active, avatarUrl, true);
    }

    public User create(
            String username,
            String password,
            String name,
            String email,
            RoleEnum roleEnum,
            boolean active,
            String avatarUrl,
            boolean mustChangePassword
    ) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            logger.warning("Attempted to create user with invalid data (null or blank username/password).");
            throw new IllegalArgumentException("Username and password are required.");
        }

        if (!em.createNamedQuery("User.findByUsername", User.class)
                .setParameter("username", username)
                .getResultList().isEmpty()) {
            logger.warning("Attempted to create a duplicate user: " + username);
            throw new IllegalArgumentException("Username already exists.");
        }

        String hashed = BCrypt.hashpw(password, BCrypt.gensalt());
        Role role = em.find(Role.class, roleEnum.getValue());
        if (role == null) {
            logger.severe("Invalid role while creating user: " + roleEnum);
            throw new IllegalArgumentException("Invalid role.");
        }

        User user = new User(username, hashed, name, email, roleEnum, active);
        user.setMustChangePassword(mustChangePassword);
        if (avatarUrl != null) {
            user.setAvatarUrl(avatarUrl.isBlank() ? null : avatarUrl);
        }
        em.persist(user);
        logger.info("New user created: " + username + " (" + roleEnum + ")");
        return user;
    }

    public List<User> getAll() {
        List<User> users = em.createNamedQuery("User.getAll", User.class).getResultList();
        logger.fine("Loaded " + users.size() + " users from the database.");
        return users;
    }

    public User findByUsername(String username) {
        if (username == null || username.isBlank()) {
            logger.warning("Attempted to find user with null or empty username.");
            return null;
        }

        TypedQuery<User> query = em.createNamedQuery("User.findByUsername", User.class)
                .setParameter("username", username);
        List<User> users = query.getResultList();

        User user = users.isEmpty() ? null : users.get(0);
        logger.fine("User lookup by username '" + username + "' → " + (user != null ? "found" : "not found"));
        return user;
    }

    public User findByEmail(String email) {
        if (email == null || email.isBlank()) {
            logger.warning("Attempted to find user with empty email.");
            return null;
        }

        TypedQuery<User> query = em.createNamedQuery("User.findByEmail", User.class)
                .setParameter("email", email);
        List<User> users = query.getResultList();

        User user = users.isEmpty() ? null : users.get(0);
        logger.fine("User lookup by email '" + email + "' → " + (user != null ? "found" : "not found"));
        return user;
    }

    public void update(Long id, String name, String email, RoleEnum roleEnum, boolean active, String avatarUrl) {
        if (id == null) {
            logger.warning("Attempted to update user with null ID.");
            return;
        }

        User user = em.find(User.class, id);
        if (user == null) {
            logger.warning("User not found (ID: " + id + ")");
            return;
        }

        user.setName(name);
        user.setEmail(email);
        user.setRole(roleEnum);
        user.setActive(active);
        if (avatarUrl != null) {
            user.setAvatarUrl(avatarUrl.isBlank() ? null : avatarUrl);
        }
        em.merge(user);
        logger.info("User updated: " + user.getUsername() + " → Role: " + roleEnum + ", Active: " + active);
    }

    public User updateAvatar(Long id, String avatarUrl) {
        if (id == null) {
            logger.warning("Attempted to update avatar with null ID.");
            return null;
        }

        User user = em.find(User.class, id);
        if (user == null) {
            logger.warning("User not found for avatar update (ID: " + id + ")");
            return null;
        }

        user.setAvatarUrl(avatarUrl);
        return em.merge(user);
    }

    public void updatePassword(Long id, String newPassword) {
        if (id == null || newPassword == null || newPassword.isBlank()) {
            logger.warning("Attempted to change password with invalid parameters.");
            return;
        }

        User user = em.find(User.class, id);
        if (user == null) {
            logger.warning("User not found for password update (ID: " + id + ")");
            return;
        }

        String hashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        user.setPassword(hashed);
        em.merge(user);
        logger.info("Password updated for user: " + user.getUsername());
    }

    @Transactional
    public boolean changePassword(String username, String currentPassword, String newPassword) {
        if (username == null || username.isBlank() || currentPassword == null || newPassword == null) {
            logger.warning("Attempted to change password with invalid parameters.");
            return false;
        }

        User user = findByUsername(username);
        if (user == null) {
            logger.warning("User not found for password change (username: " + username + ")");
            return false;
        }

        if (!BCrypt.checkpw(currentPassword, user.getPassword())) {
            logger.warning("Invalid current password for user: " + username);
            return false;
        }

        String hashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        user.setPassword(hashed);
        user.setMustChangePassword(false);
        em.merge(user);
        logger.info("Password changed for user: " + username);
        return true;
    }

    public void setActive(Long id, boolean active) {
        if (id == null) {
            logger.warning("Attempted to change active/inactive status with null ID.");
            return;
        }

        User user = em.find(User.class, id);
        if (user == null) {
            logger.warning("User not found (ID: " + id + ")");
            return;
        }

        user.setActive(active);
        em.merge(user);
        logger.info("User '" + user.getUsername() + "' status changed to " + (active ? "active" : "inactive"));
    }

    public void delete(Long id) {
        if (id == null) {
            logger.warning("Attempted to delete user with null ID.");
            return;
        }

        User user = em.find(User.class, id);
        if (user == null) {
            logger.warning("User not found for deletion (ID: " + id + ")");
            return;
        }

        em.remove(user);
        logger.info("User deleted: " + user.getUsername());
    }

    @Transactional
    public String generateResetToken(User user) {
        if (user == null) 
            return null;

        String token = java.util.UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setResetTokenExpiration(LocalDateTime.now().plusHours(1));
        em.merge(user);
        logger.info("Generated reset token for user: " + user.getUsername());
        return token;
    }

    public boolean isResetTokenValid(String token) {
        return findByValidResetToken(token) != null;
    }

    public User findByValidResetToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        List<User> users = em.createQuery(
                        "SELECT u FROM User u " +
                        "WHERE u.resetToken = :token " +
                        "AND u.resetTokenExpiration IS NOT NULL " +
                        "AND u.resetTokenExpiration > CURRENT_TIMESTAMP",
                        User.class)
                .setParameter("token", token)
                .getResultList();

        return users.isEmpty() ? null : users.get(0);
    }


    @Transactional
    public User resetPassword(String token, String newPassword) {
        if (token == null || newPassword == null || newPassword.isBlank()) return null;
        if (!PasswordPolicy.isStrongPassword(newPassword)) {
            logger.warning("Weak password reset attempt.");
            return null;
        }

        User user = findByValidResetToken(token);
        if (user == null) {
            logger.warning("Invalid or expired password reset token used: " + token);
            return null;
        }

        String hashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        user.setPassword(hashed);
        user.setMustChangePassword(false);
        user.setResetToken(null);
        user.setResetTokenExpiration(null);
        User managedUser = em.merge(user);
        em.flush();

        logger.info("Password reset successfully for user: " + managedUser.getUsername());
        return managedUser;
    }

    public String storeAvatar(User user, InputStream fileInputStream, String originalFileName) throws IOException {
        if (user == null || fileInputStream == null || originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException("User, file stream and filename are required.");
        }

        Path baseDir = resolveAvatarBaseDir();
        removeManagedAvatar(baseDir, user.getAvatarUrl());

        String safeUser = user.getUsername() == null ? "user" : user.getUsername().replaceAll("[^a-zA-Z0-9\\-_]", "_");
        String safeFileName = originalFileName.replaceAll("[^a-zA-Z0-9\\.\\-_]", "_");
        String uniqueName = safeUser + "_" + System.currentTimeMillis() + "_" + safeFileName;
        Path filePath = baseDir.resolve(uniqueName);

        long total = 0;
        try (OutputStream out = Files.newOutputStream(filePath)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = fileInputStream.read(buffer)) != -1) {
                total += read;
                if (total > MAX_AVATAR_BYTES) {
                    throw new IllegalArgumentException("Ficheiro demasiado grande. Tamanho maximo: 2 MB.");
                }
                out.write(buffer, 0, read);
            }
        } catch (IllegalArgumentException e) {
            Files.deleteIfExists(filePath);
            throw e;
        } catch (IOException e) {
            Files.deleteIfExists(filePath);
            throw e;
        }
        return uniqueName;
    }

    public Path resolveAvatarPath(String fileName) throws IOException {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Filename is required.");
        }
        Path baseDir = resolveAvatarBaseDir();
        return baseDir.resolve(fileName);
    }

    private Path resolveAvatarBaseDir() throws IOException {
        String basePath = System.getenv("USER_AVATAR_PATH");
        if (basePath == null || basePath.isBlank()) {
            String localAvatarsPath = resolveLocalAvatarsPath();
            if (localAvatarsPath != null) {
                basePath = localAvatarsPath;
            }
        }
        if (basePath == null || basePath.isBlank()) {
            String jbossDataDir = System.getProperty("jboss.server.data.dir");
            if (jbossDataDir != null && !jbossDataDir.isBlank()) {
                basePath = Paths.get(jbossDataDir, "avatars").toString();
            } else {
                basePath = Paths.get(
                        System.getProperty("java.io.tmpdir", "/tmp"),
                        "dae_avatars"
                ).toString();
            }
        }

        Path baseDir = Paths.get(basePath);
        if (!Files.exists(baseDir)) Files.createDirectories(baseDir);

        if (!Files.isWritable(baseDir)) {
            Path fallbackDir = Paths.get(
                    System.getProperty("java.io.tmpdir", "/tmp"),
                    "dae_avatars"
            );
            if (!baseDir.equals(fallbackDir)) {
                Files.createDirectories(fallbackDir);
                if (Files.isWritable(fallbackDir)) {
                    logger.warning("Avatar storage path not writable: " + baseDir + ". Falling back to " + fallbackDir);
                    baseDir = fallbackDir;
                } else {
                    throw new IOException("Avatar storage directory not writable: " + baseDir);
                }
            } else {
                throw new IOException("Avatar storage directory not writable: " + baseDir);
            }
        }

        return baseDir;
    }

    private String resolveLocalAvatarsPath() {
        String workingDir = System.getProperty("user.dir");
        if (workingDir == null || workingDir.isBlank()) {
            return null;
        }
        Path basePath = Paths.get(workingDir);
        Path direct = basePath.resolve("avatars");
        if (Files.isDirectory(direct)) {
            return direct.toString();
        }
        Path repo = basePath.resolve("backend").resolve("avatars");
        if (Files.isDirectory(repo)) {
            return repo.toString();
        }
        return null;
    }

    private void removeManagedAvatar(Path baseDir, String avatarUrl) {
        String fileName = extractManagedAvatarFileName(avatarUrl);
        if (fileName == null) return;
        try {
            Path existing = baseDir.resolve(fileName);
            if (Files.exists(existing) && Files.isRegularFile(existing)) {
                Files.delete(existing);
            }
        } catch (IOException e) {
            logger.warning("Failed to remove previous avatar file: " + e.getMessage());
        }
    }

    private String extractManagedAvatarFileName(String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) return null;
        int idx = avatarUrl.lastIndexOf("/avatar/");
        if (idx < 0) return null;
        String fileName = avatarUrl.substring(idx + "/avatar/".length()).trim();
        return fileName.isBlank() ? null : fileName;
    }

}
