package tn.isims.studenthubtn.tp.studenthub;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import tn.isims.studenthubtn.tp.studenthub.reminders.ReminderScheduler;
import tn.isims.studenthubtn.tp.studenthub.utils.AppPrefs;

/**
 * Point de départ de l'application (déclaré dans le manifeste), exécuté avant le premier écran.
 * TP 8 : applique le thème choisi et prépare les rappels.
 */
public class StudentHubApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppPrefs.themeMode(this));
        ReminderScheduler.createChannel(this);
        if (AppPrefs.remindersEnabled(this)) ReminderScheduler.schedule(this);
    }
}
