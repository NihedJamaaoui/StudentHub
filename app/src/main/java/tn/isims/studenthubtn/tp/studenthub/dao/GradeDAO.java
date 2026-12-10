package tn.isims.studenthubtn.tp.studenthub.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.db.DatabaseHelper;
import tn.isims.studenthubtn.tp.studenthub.model.Grade;

/**
 * Accès à la table grades (TP 8, v2.1).
 * Comme pour les tâches, chaque requête est filtrée par user_id :
 * un compte ne voit et ne supprime jamais les notes d'un autre compte.
 */
public class GradeDAO {

    private final DatabaseHelper dbHelper;

    private static final String SELECT_WITH_SUBJECT =
            "SELECT g.*, s." + DatabaseHelper.COL_SUB_NAME + " AS subject_name"
                    + " FROM " + DatabaseHelper.TABLE_GRADES + " g"
                    + " JOIN " + DatabaseHelper.TABLE_SUBJECTS + " s ON s."
                    + DatabaseHelper.COL_SUB_ID + " = g." + DatabaseHelper.COL_GRADE_SUBJECT_ID;

    public GradeDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public long insert(Grade g) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_GRADE_LABEL, g.getLabel());
        cv.put(DatabaseHelper.COL_GRADE_VALUE, g.getValue());
        cv.put(DatabaseHelper.COL_GRADE_MAX, g.getMaxValue());
        cv.put(DatabaseHelper.COL_GRADE_COEF, g.getCoefficient());
        cv.put(DatabaseHelper.COL_GRADE_DATE, g.getDate());
        cv.put(DatabaseHelper.COL_GRADE_SUBJECT_ID, g.getSubjectId());
        cv.put(DatabaseHelper.COL_GRADE_USER_ID, g.getUserId());
        return db.insert(DatabaseHelper.TABLE_GRADES, null, cv);
    }

    public int delete(int gradeId, int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_GRADES,
                DatabaseHelper.COL_GRADE_ID + " = ? AND " + DatabaseHelper.COL_GRADE_USER_ID + " = ?",
                new String[]{String.valueOf(gradeId), String.valueOf(userId)});
    }

    /** Notes d'une matière, la plus récente en premier. */
    public List<Grade> findBySubject(int subjectId, int userId) {
        return query(SELECT_WITH_SUBJECT + " WHERE g." + DatabaseHelper.COL_GRADE_SUBJECT_ID + " = ? AND g."
                        + DatabaseHelper.COL_GRADE_USER_ID + " = ? ORDER BY g." + DatabaseHelper.COL_GRADE_ID + " DESC",
                String.valueOf(subjectId), String.valueOf(userId));
    }

    /** Toutes les notes de l'utilisateur (pour la moyenne générale et la sauvegarde). */
    public List<Grade> findByUser(int userId) {
        return query(SELECT_WITH_SUBJECT + " WHERE g." + DatabaseHelper.COL_GRADE_USER_ID + " = ?"
                        + " ORDER BY s." + DatabaseHelper.COL_SUB_NAME + " ASC, g." + DatabaseHelper.COL_GRADE_ID + " DESC",
                String.valueOf(userId));
    }

    private List<Grade> query(String sql, String... args) {
        List<Grade> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);
        while (c.moveToNext()) {
            Grade g = new Grade();
            g.setId(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_ID)));
            g.setLabel(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_LABEL)));
            g.setValue(c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_VALUE)));
            g.setMaxValue(c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_MAX)));
            g.setCoefficient(c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_COEF)));
            g.setDate(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_DATE)));
            g.setSubjectId(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_SUBJECT_ID)));
            g.setUserId(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_GRADE_USER_ID)));
            g.setSubjectName(c.getString(c.getColumnIndexOrThrow("subject_name")));
            list.add(g);
        }
        c.close();
        return list;
    }
}
