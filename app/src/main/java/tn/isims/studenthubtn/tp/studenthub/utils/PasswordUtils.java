package tn.isims.studenthubtn.tp.studenthub.utils;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Les mots de passe ne sont plus enregistrés en clair : on garde « sha256$sel$empreinte ».
 * Le sel (aléatoire, différent pour chaque compte) empêche de reconnaître deux mots de passe identiques.
 * Les anciens comptes (mot de passe en clair) restent compatibles et sont convertis à la connexion.
 */
public final class PasswordUtils {

    private static final String PREFIX = "sha256$";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtils() {}

    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP);
        return PREFIX + saltB64 + "$" + digest(saltB64, password);
    }

    public static boolean verify(String password, String stored) {
        if (stored == null || password == null) return false;
        if (!isHashed(stored)) return stored.equals(password); // ancien compte
        String[] parts = stored.split("\\$");
        if (parts.length != 3) return false;
        // Comparaison en temps constant
        return MessageDigest.isEqual(
                digest(parts[1], password).getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8));
    }

    public static boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    private static String digest(String saltB64, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(saltB64.getBytes(StandardCharsets.UTF_8));
            byte[] out = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
