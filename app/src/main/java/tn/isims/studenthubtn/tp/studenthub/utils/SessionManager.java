package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF = "studenthub_session";
    private static final String KEY_USER_ID = "user_id";
    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void setUserId(int id) { prefs.edit().putInt(KEY_USER_ID, id).apply(); }
    public int getUserId() { return prefs.getInt(KEY_USER_ID, -1); }
    public boolean isLoggedIn() { return getUserId() != -1; }
    public void logout() { prefs.edit().clear().apply(); }
}
