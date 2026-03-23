package pt.ipleiria.estg.ei.dae.project.utils;

import java.security.SecureRandom;

public final class PasswordPolicy {
    private static final String STRONG_PASSWORD_REGEX = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$";
    private static final String REQUIREMENTS_MESSAGE =
            "Password invalida. Use pelo menos 8 caracteres, 1 maiuscula, 1 numero e 1 especial";
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SYMBOLS = "!@#$%^&*";
    private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordPolicy() {}

    public static boolean isStrongPassword(String password) {
        if (password == null) return false;
        return password.matches(STRONG_PASSWORD_REGEX);
    }

    public static String requirementsMessage() {
        return REQUIREMENTS_MESSAGE;
    }

    public static String generateTemporaryPassword() {
        char[] password = new char[12];
        password[0] = randomChar(UPPER);
        password[1] = randomChar(LOWER);
        password[2] = randomChar(DIGITS);
        password[3] = randomChar(SYMBOLS);

        for (int i = 4; i < password.length; i++) {
            password[i] = randomChar(ALL);
        }

        for (int i = password.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char temp = password[i];
            password[i] = password[j];
            password[j] = temp;
        }

        return new String(password);
    }

    private static char randomChar(String chars) {
        return chars.charAt(RANDOM.nextInt(chars.length()));
    }
}
