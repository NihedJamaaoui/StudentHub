package tn.isims.studenthubtn.tp.studenthub.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Stockage sécurisé des mots de passe (TP 8 — Axe 2 Sécurité).
 *
 * Format actuel : « pbkdf2$itérations$sel$empreinte » (sel et empreinte en hexadécimal).
 * PBKDF2 applique la fonction de hachage des milliers de fois : deviner un mot de passe
 * par essais successifs devient très lent, contrairement à un simple SHA-256.
 *
 * Formats plus anciens encore acceptés (puis convertis à la connexion suivante) :
 *  - « sha256$sel$empreinte » (TP 7) ;
 *  - mot de passe en clair (TP 5 et 6).
 *
 * Cette classe n'utilise que du Java standard : elle est testée par des tests unitaires.
 */
public final class PasswordUtils {

    private static final String PBKDF2_PREFIX = "pbkdf2$";
    private static final String SHA256_PREFIX = "sha256$";
    // PBKDF2WithHmacSHA1 est disponible sur toutes les versions d'Android (minSdk 24)
    private static final String ALGORITHM = "PBKDF2WithHmacSHA1";
    static final int ITERATIONS = 20000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtils() {}

    /** Calcule l'empreinte à enregistrer pour un nouveau mot de passe. */
    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return PBKDF2_PREFIX + ITERATIONS + "$" + toHex(salt) + "$" + toHex(pbkdf2(password, salt, ITERATIONS));
    }

    /** Vérifie un mot de passe saisi contre la valeur enregistrée (tous formats). */
    public static boolean verify(String password, String stored) {
        if (stored == null || password == null) return false;

        if (stored.startsWith(PBKDF2_PREFIX)) {
            String[] p = stored.split("\\$");
            if (p.length != 4) return false;
            try {
                int iterations = Integer.parseInt(p[1]);
                byte[] expected = fromHex(p[3]);
                byte[] actual = pbkdf2(password, fromHex(p[2]), iterations);
                return MessageDigest.isEqual(expected, actual);   // comparaison en temps constant
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        if (stored.startsWith(SHA256_PREFIX)) {
            String[] p = stored.split("\\$");
            if (p.length != 3) return false;
            return MessageDigest.isEqual(legacySha256(p[1], password).getBytes(StandardCharsets.UTF_8),
                    p[2].getBytes(StandardCharsets.UTF_8));
        }
        return stored.equals(password); // très ancien compte, mot de passe en clair
    }

    /** Vrai si la valeur enregistrée doit être recalculée au format actuel. */
    public static boolean needsRehash(String stored) {
        return stored == null || !stored.startsWith(PBKDF2_PREFIX);
    }

    // ----------------------------------------------------------------------

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Ancien format du TP 7 : SHA-256(sel + mot de passe), encodé en Base64. */
    private static String legacySha256(String saltB64, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(saltB64.getBytes(StandardCharsets.UTF_8));
            byte[] out = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(out, android.util.Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    static byte[] fromHex(String hex) {
        if (hex.length() % 2 != 0) throw new IllegalArgumentException("hex");
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }
}
