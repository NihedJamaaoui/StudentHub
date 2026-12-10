package tn.isims.studenthubtn.tp.studenthub.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.db.DatabaseHelper;
import tn.isims.studenthubtn.tp.studenthub.model.Task;

/** Accès à la table tasks : ajout, lecture, modification, suppression et statistiques. */
public class TaskDAO {

    /** Ordres de tri proposés dans la liste. */
    public enum Sort { DUE_DATE, PRIORITY, RECENT }

    private final DatabaseHelper dbHelper;

    // SELECT commun : chaque tâche avec le nom et le code de sa matière (JOIN tasks / subjects)
    private static final String SELECT_WITH_SUBJECT =
            "SELECT t.*, s." + DatabaseHelper.COL_SUB_NAME + " AS subject_name, s."
                    + DatabaseHelper.COL_SUB_CODE + " AS subject_code"
                    + " FROM " + DatabaseHelper.TABLE_TASKS + " t"
                    + " JOIN " + DatabaseHelper.TABLE_SUBJECTS + " s ON s."
                    + DatabaseHelper.COL_SUB_ID + " = t." + DatabaseHelper.COL_TASK_SUBJECT_ID;

    // Tâches terminées en bas, puis date limite croissante (sans date à la fin)
    private static final String ORDER_DUE =
            " ORDER BY (t.status = 'DONE'), (t.due_date IS NULL OR t.due_date = ''), t.due_date ASC, t.id DESC";
    private static final String ORDER_PRIORITY =
            " ORDER BY (t.status = 'DONE'), CASE t.priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END,"
                    + " t.due_date ASC";
    private static final String ORDER_RECENT = " ORDER BY t.id DESC";

    public TaskDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    // ========================= Écriture =========================

    public long insert(Task t) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id = db.insert(DatabaseHelper.TABLE_TASKS, null, toValues(t));
        return id;
    }

    public int update(Task t) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.update(DatabaseHelper.TABLE_TASKS, toValues(t),
                DatabaseHelper.COL_TASK_ID + " = ? AND " + DatabaseHelper.COL_TASK_USER_ID + " = ?",
                new String[]{String.valueOf(t.getId()), String.valueOf(t.getUserId())});
        return rows;
    }

    /** Change uniquement le statut (depuis la liste ou l'écran de détails). */
    public int updateStatus(int taskId, int userId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_TASK_STATUS, status);
        int rows = db.update(DatabaseHelper.TABLE_TASKS, cv,
                DatabaseHelper.COL_TASK_ID + " = ? AND " + DatabaseHelper.COL_TASK_USER_ID + " = ?",
                new String[]{String.valueOf(taskId), String.valueOf(userId)});
        return rows;
    }

    /** Le user_id dans la condition empêche de supprimer la tâche d'un autre compte. */
    public int delete(int taskId, int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(DatabaseHelper.TABLE_TASKS,
                DatabaseHelper.COL_TASK_ID + " = ? AND " + DatabaseHelper.COL_TASK_USER_ID + " = ?",
                new String[]{String.valueOf(taskId), String.valueOf(userId)});
        return rows;
    }

    /** Réinsère une tâche supprimée (bouton « Annuler » après une suppression). */
    public long restore(Task t) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = toValues(t);
        cv.put(DatabaseHelper.COL_TASK_ID, t.getId());
        long id = db.insert(DatabaseHelper.TABLE_TASKS, null, cv);
        return id;
    }

    // ========================= Lecture =========================

    /** Toutes les tâches de l'utilisateur connecté, avec le nom de leur matière. */
    public List<Task> findByUser(int userId) {
        return findByUser(userId, Sort.DUE_DATE);
    }

    public List<Task> findByUser(int userId, Sort sort) {
        String order = sort == Sort.PRIORITY ? ORDER_PRIORITY
                : sort == Sort.RECENT ? ORDER_RECENT : ORDER_DUE;
        return query(SELECT_WITH_SUBJECT + " WHERE t." + DatabaseHelper.COL_TASK_USER_ID + " = ?" + order,
                String.valueOf(userId));
    }

    /** Toutes les tâches d'une matière : WHERE subject_id = ? */
    public List<Task> findBySubject(int subjectId, int userId) {
        return query(SELECT_WITH_SUBJECT + " WHERE t." + DatabaseHelper.COL_TASK_SUBJECT_ID + " = ? AND t."
                        + DatabaseHelper.COL_TASK_USER_ID + " = ?" + ORDER_DUE,
                String.valueOf(subjectId), String.valueOf(userId));
    }

    /** Prochaines échéances : tâches non terminées dont la date limite est aujourd'hui ou plus tard. */
    public List<Task> findUpcoming(int userId, String todayIso, int limit) {
        return query(SELECT_WITH_SUBJECT + " WHERE t." + DatabaseHelper.COL_TASK_USER_ID + " = ?"
                        + " AND t.status != 'DONE' AND t.due_date >= ?"
                        + " ORDER BY t.due_date ASC LIMIT " + limit,
                String.valueOf(userId), todayIso);
    }

    public Task findById(int taskId, int userId) {
        List<Task> list = query(SELECT_WITH_SUBJECT + " WHERE t." + DatabaseHelper.COL_TASK_ID + " = ? AND t."
                + DatabaseHelper.COL_TASK_USER_ID + " = ?", String.valueOf(taskId), String.valueOf(userId));
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * TP 8 (v2.1) : recherche globale dans le titre et la description des tâches.
     * Le texte est passé en paramètre (?) : aucune injection SQL possible.
     */
    public List<Task> search(int userId, String text) {
        String like = "%" + escapeLike(text) + "%";
        return query(SELECT_WITH_SUBJECT + " WHERE t." + DatabaseHelper.COL_TASK_USER_ID + " = ?"
                        + " AND (t." + DatabaseHelper.COL_TASK_TITLE + " LIKE ? ESCAPE '\\'"
                        + " OR t." + DatabaseHelper.COL_TASK_DESC + " LIKE ? ESCAPE '\\')" + ORDER_DUE
                        + " LIMIT 50",
                String.valueOf(userId), like, like);
    }

    /** Les caractères % et _ sont des jokers en SQL : on les protège pour chercher le texte exact. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    // ========================= Statistiques =========================

    /** Nombre de tâches par statut : [à faire, en cours, terminées]. */
    public int[] countByStatus(int userId) {
        int[] counts = new int[3];
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + DatabaseHelper.COL_TASK_STATUS + ", COUNT(*) FROM "
                + DatabaseHelper.TABLE_TASKS + " WHERE " + DatabaseHelper.COL_TASK_USER_ID + " = ? GROUP BY "
                + DatabaseHelper.COL_TASK_STATUS, new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            String status = c.getString(0);
            int n = c.getInt(1);
            if (Task.STATUS_DONE.equals(status)) counts[2] += n;
            else if (Task.STATUS_IN_PROGRESS.equals(status)) counts[1] += n;
            else counts[0] += n;
        }
        c.close();
        return counts;
    }

    /** Tâches en retard : date dépassée et statut différent de « Terminée ». */
    public int countOverdue(int userId, String todayIso) {
        return count("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_TASKS + " WHERE "
                + DatabaseHelper.COL_TASK_USER_ID + " = ? AND status != 'DONE' AND due_date != '' AND due_date < ?",
                String.valueOf(userId), todayIso);
    }

    public int countBySubject(int subjectId) {
        return count("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_TASKS + " WHERE "
                + DatabaseHelper.COL_TASK_SUBJECT_ID + " = ?", String.valueOf(subjectId));
    }

    // ========================= Outils =========================

    private ContentValues toValues(Task t) {
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_TASK_TITLE, t.getTitle());
        cv.put(DatabaseHelper.COL_TASK_DESC, t.getDescription());
        cv.put(DatabaseHelper.COL_TASK_DUE_DATE, t.getDueDate());
        cv.put(DatabaseHelper.COL_TASK_PRIORITY, t.getPriority());
        cv.put(DatabaseHelper.COL_TASK_STATUS, t.getStatus());
        cv.put(DatabaseHelper.COL_TASK_SUBJECT_ID, t.getSubjectId());
        cv.put(DatabaseHelper.COL_TASK_USER_ID, t.getUserId());
        return cv;
    }

    private List<Task> query(String sql, String... args) {
        List<Task> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);
        while (c.moveToNext()) list.add(cursorToTask(c));
        c.close();
        return list;
    }

    private int count(String sql, String... args) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    private Task cursorToTask(Cursor c) {
        Task t = new Task(
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_ID)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_TITLE)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_DESC)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_DUE_DATE)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_PRIORITY)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_STATUS)),
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_SUBJECT_ID)),
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_TASK_USER_ID)));
        int nameIdx = c.getColumnIndex("subject_name");
        if (nameIdx >= 0) t.setSubjectName(c.getString(nameIdx));
        int codeIdx = c.getColumnIndex("subject_code");
        if (codeIdx >= 0) t.setSubjectCode(c.getString(codeIdx));
        return t;
    }
}
