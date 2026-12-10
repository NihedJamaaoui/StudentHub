package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Protection contre les essais de mots de passe en série (TP 8 — Axe 2 Sécurité).
 * Après 5 échecs pour une même adresse e-mail, la connexion est bloquée 30 secondes,
 * puis 60, 120... (le délai double à chaque nouvelle série d'échecs, 15 minutes au plus).
 */
public class LoginThrottle {

    public static final int MAX_ATTEMPTS = 5;
    private static final long BASE_LOCK_MS = 30_000L;
    private static final long MAX_LOCK_MS = 15 * 60_000L;

    private final SharedPreferences prefs;

    public LoginThrottle(Context context) {
        prefs = context.getSharedPreferences("studenthub_login_throttle", Context.MODE_PRIVATE);
    }

    /** Durée du blocage après la n-ième série d'échecs (calcul pur, testé). */
    public static long lockDurationMs(int lockCount) {
        long d = BASE_LOCK_MS;
        for (int i = 1; i < lockCount && d < MAX_LOCK_MS; i++) d *= 2;
        return Math.min(d, MAX_LOCK_MS);
    }

    private static String key(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Millisecondes restantes avant de pouvoir réessayer (0 = pas bloqué). */
    public long remainingLockMs(String email) {
        long until = prefs.getLong(key(email) + ".until", 0);
        return Math.max(0, until - System.currentTimeMillis());
    }

    /** Enregistre un échec ; renvoie le nombre d'essais restants avant blocage. */
    public int recordFailure(String email) {
        String k = key(email);
        int failures = prefs.getInt(k + ".fails", 0) + 1;
        SharedPreferences.Editor e = prefs.edit();
        if (failures >= MAX_ATTEMPTS) {
            int locks = prefs.getInt(k + ".locks", 0) + 1;
            e.putLong(k + ".until", System.currentTimeMillis() + lockDurationMs(locks))
                    .putInt(k + ".locks", locks)
                    .putInt(k + ".fails", 0);
            failures = MAX_ATTEMPTS;
        } else {
            e.putInt(k + ".fails", failures);
        }
        e.apply();
        return MAX_ATTEMPTS - failures;
    }

    /** Connexion réussie : on efface le compteur. */
    public void reset(String email) {
        String k = key(email);
        prefs.edit().remove(k + ".fails").remove(k + ".until").remove(k + ".locks").apply();
    }
}
