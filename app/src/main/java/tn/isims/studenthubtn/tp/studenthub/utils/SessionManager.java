package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Session de l'utilisateur connecté.
 * TP 8 (sécurité) : la session expire après 30 jours sans ouvrir l'application ;
 * il faut alors se reconnecter.
 */
public class SessionManager {
    private static final String PREF = "studenthub_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_LAST_ACTIVE = "last_active";
    static final long SESSION_TIMEOUT_MS = 30L * 24 * 60 * 60 * 1000;

    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void setUserId(int id) {
        prefs.edit().putInt(KEY_USER_ID, id).putLong(KEY_LAST_ACTIVE, System.currentTimeMillis()).apply();
    }

    public int getUserId() { return prefs.getInt(KEY_USER_ID, -1); }

    /** Connecté si une session existe et n'a pas expiré. */
    public boolean isLoggedIn() {
        if (getUserId() == -1) return false;
        long last = prefs.getLong(KEY_LAST_ACTIVE, System.currentTimeMillis());
        if (System.currentTimeMillis() - last > SESSION_TIMEOUT_MS) {
            logout();
            return false;
        }
        return true;
    }

    /** Appelé à chaque ouverture de l'accueil : la session reste active. */
    public void touch() {
        if (getUserId() != -1) prefs.edit().putLong(KEY_LAST_ACTIVE, System.currentTimeMillis()).apply();
    }

    public void logout() { prefs.edit().clear().apply(); }
}
