package tn.isims.studenthubtn.tp.studenthub.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import tn.isims.studenthubtn.tp.studenthub.utils.AppPrefs;

/** Les alarmes sont effacées au redémarrage du téléphone : on reprogramme le rappel. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) && AppPrefs.remindersEnabled(context)) {
            ReminderScheduler.schedule(context);
        }
    }
}
