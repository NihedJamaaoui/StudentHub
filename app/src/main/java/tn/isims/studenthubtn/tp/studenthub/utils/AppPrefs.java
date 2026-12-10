package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Préférences de l'application (TP 8) : thème choisi et rappels quotidiens. */
public final class AppPrefs {

    private static final String PREF = "studenthub_prefs";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_REMINDERS = "reminders_enabled";

    private AppPrefs() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    // ----- Thème : système, clair ou sombre -----

    public static int themeMode(Context c) {
        return prefs(c).getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static void setThemeMode(Context c, int mode) {
        prefs(c).edit().putInt(KEY_THEME, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    // ----- Rappels -----

    public static boolean remindersEnabled(Context c) {
        return prefs(c).getBoolean(KEY_REMINDERS, false);
    }

    public static void setRemindersEnabled(Context c, boolean enabled) {
        prefs(c).edit().putBoolean(KEY_REMINDERS, enabled).apply();
    }
}
