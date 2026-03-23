package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;

import java.io.Serializable;

public class AuthDTO implements Serializable {

    public static class LoginRequest implements Serializable {
        private String username;
        private String password;

        public LoginRequest() {}

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest implements Serializable {
        private String username;
        private String name;
        private String email;
        private String password;

        public RegisterRequest() {}

        public RegisterRequest(String username, String name, String email, String password) {
            this.username = username;
            this.name = name;
            this.email = email;
            this.password = password;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class TokenResponse implements Serializable {
        private String token;
        private RoleEnum roleEnum;
        private String username;

        public TokenResponse() {}

        public TokenResponse(String token, RoleEnum roleEnum, String username) {
            this.token = token;
            this.roleEnum = roleEnum;
            this.username = username;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }

        public RoleEnum getRole() { return roleEnum; }
        public void setRole(RoleEnum roleEnum) { this.roleEnum = roleEnum; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
    }
}
