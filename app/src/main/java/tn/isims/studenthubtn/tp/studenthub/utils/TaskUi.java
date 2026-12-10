package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.model.Task;

/** Affichage des tâches : textes traduits, couleurs et dates lisibles. */
public final class TaskUi {

    private TaskUi() {}

    /** Les statuts dans l'ordre, et les priorités dans l'ordre. */
    public static final String[] STATUSES = {Task.STATUS_TODO, Task.STATUS_IN_PROGRESS, Task.STATUS_DONE};
    public static final String[] PRIORITIES = {Task.PRIORITY_LOW, Task.PRIORITY_MEDIUM, Task.PRIORITY_HIGH};

    // ----------------------- Textes -----------------------

    public static String statusLabel(Context ctx, String status) {
        if (Task.STATUS_DONE.equals(status)) return ctx.getString(R.string.status_done);
        if (Task.STATUS_IN_PROGRESS.equals(status)) return ctx.getString(R.string.status_in_progress);
        return ctx.getString(R.string.status_todo);
    }

    public static String priorityLabel(Context ctx, String priority) {
        if (Task.PRIORITY_HIGH.equals(priority)) return ctx.getString(R.string.priority_high);
        if (Task.PRIORITY_MEDIUM.equals(priority)) return ctx.getString(R.string.priority_medium);
        return ctx.getString(R.string.priority_low);
    }

    // ----------------------- Couleurs (fond, texte) -----------------------

    public static int[] statusColors(String status) {
        if (Task.STATUS_DONE.equals(status)) return new int[]{R.color.sh_status_done_bg, R.color.sh_status_done};
        if (Task.STATUS_IN_PROGRESS.equals(status)) return new int[]{R.color.sh_status_progress_bg, R.color.sh_status_progress};
        return new int[]{R.color.sh_status_todo_bg, R.color.sh_status_todo};
    }

    public static int[] priorityColors(String priority) {
        if (Task.PRIORITY_HIGH.equals(priority)) return new int[]{R.color.sh_priority_high_bg, R.color.sh_priority_high};
        if (Task.PRIORITY_MEDIUM.equals(priority)) return new int[]{R.color.sh_priority_medium_bg, R.color.sh_priority_medium};
        return new int[]{R.color.sh_priority_low_bg, R.color.sh_priority_low};
    }

    // ----------------------- Dates -----------------------

    private static SimpleDateFormat iso() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setLenient(false);
        return f;
    }

    /** Date du jour au format enregistré (yyyy-MM-dd). */
    public static String todayIso() { return iso().format(new Date()); }

    public static String toIso(int year, int month, int day) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, day);
        return iso().format(c.getTime());
    }

    /** Date enregistrée -> Calendar (null si vide ou invalide). */
    public static Calendar parse(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) return null;
        try {
            Date d = iso().parse(isoDate);
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            return c;
        } catch (ParseException e) {
            return null;
        }
    }

    /** « 10 déc. 2026 » en français, « Dec 10, 2026 » en anglais. */
    public static String formatDate(Context ctx, String isoDate) {
        Calendar c = parse(isoDate);
        if (c == null) return ctx.getString(R.string.task_no_due_date);
        return DateFormat.getDateInstance(DateFormat.MEDIUM, UiUtils.currentLocale(ctx)).format(c.getTime());
    }

    /** Nombre de jours entre aujourd'hui et la date (négatif = dépassée). */
    public static long daysUntil(String isoDate) {
        Calendar due = parse(isoDate);
        if (due == null) return Long.MAX_VALUE;
        Calendar today = parse(todayIso());
        // Arrondi : un jour de changement d'heure dure 23 ou 25 h
        return Math.round((due.getTimeInMillis() - today.getTimeInMillis()) / 86_400_000.0);
    }

    /** Une tâche est en retard si sa date est dépassée et qu'elle n'est pas terminée. */
    public static boolean isOverdue(Task t) {
        return !t.isDone() && daysUntil(t.getDueDate()) < 0;
    }

    /** « Aujourd'hui », « Demain », « Dans 3 jours », « En retard de 2 jours »... */
    public static String relative(Context ctx, String isoDate) {
        long d = daysUntil(isoDate);
        if (d == Long.MAX_VALUE) return ctx.getString(R.string.task_no_due_date);
        if (d == 0) return ctx.getString(R.string.due_today);
        if (d == 1) return ctx.getString(R.string.due_tomorrow);
        if (d > 1) return ctx.getResources().getQuantityString(R.plurals.due_in_days, (int) d, (int) d);
        int late = (int) -d;
        return ctx.getResources().getQuantityString(R.plurals.overdue_days, late, late);
    }
}
