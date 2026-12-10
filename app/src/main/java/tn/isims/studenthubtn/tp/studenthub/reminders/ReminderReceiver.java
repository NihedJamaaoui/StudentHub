package tn.isims.studenthubtn.tp.studenthub.reminders;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;
import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.TasksActivity;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.AppPrefs;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/**
 * Reçoit l'alarme quotidienne et affiche une notification résumant :
 * les tâches en retard, celles d'aujourd'hui et celles de demain (utilisateur connecté uniquement).
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final int NOTIFICATION_ID = 7008;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!AppPrefs.remindersEnabled(context)) return;
        showSummary(context, false);
    }

    /**
     * Construit et affiche le résumé. Avec force = true (bouton « Tester »),
     * une notification est affichée même s'il n'y a rien à rappeler.
     * Renvoie false si la notification n'a pas pu être affichée (permission refusée).
     */
    public static boolean showSummary(Context context, boolean force) {
        SessionManager session = new SessionManager(context);
        if (!session.isLoggedIn()) return false;
        int userId = session.getUserId();

        TaskDAO dao = new TaskDAO(context);
        String today = TaskUi.todayIso();
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, 1);
        String tomorrow = TaskUi.toIso(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));

        int overdue = dao.countOverdue(userId, today);
        int dueToday = 0, dueTomorrow = 0;
        List<Task> upcoming = dao.findUpcoming(userId, today, 50);
        for (Task t : upcoming) {
            if (today.equals(t.getDueDate())) dueToday++;
            else if (tomorrow.equals(t.getDueDate())) dueTomorrow++;
        }
        if (!force && overdue + dueToday + dueTomorrow == 0) return true;   // rien à rappeler

        String text = overdue + dueToday + dueTomorrow == 0
                ? context.getString(R.string.reminder_nothing)
                : context.getString(R.string.reminder_text, dueToday, dueTomorrow, overdue);

        Intent open = new Intent(context, TasksActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (overdue > 0) open.putExtra("filter", "OVERDUE");
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_task)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        // Android 13+ : il faut la permission de notifier
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, b.build());
        return true;
    }
}
