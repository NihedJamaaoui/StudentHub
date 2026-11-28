package tn.isims.studenthubtn.tp.studenthub.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import tn.isims.studenthubtn.tp.studenthub.db.DatabaseHelper;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;

public class SubjectDAO {
    private final DatabaseHelper dbHelper;

    public SubjectDAO(Context context) {
        this.dbHelper = new DatabaseHelper(context);
    }

    public long insert(Subject s) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_SUB_NAME, s.getName());
        cv.put(DatabaseHelper.COL_SUB_CODE, s.getCode());
        cv.put(DatabaseHelper.COL_SUB_TEACHER, s.getTeacher());
        cv.put(DatabaseHelper.COL_SUB_DESC, s.getDescription());
        cv.put(DatabaseHelper.COL_SUB_USER_ID, s.getUserId());
        long id = db.insert(DatabaseHelper.TABLE_SUBJECTS, null, cv);
        db.close();
        return id;
    }

    public List<Subject> findByUser(int userId) {
        List<Subject> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_SUBJECTS, null,
                DatabaseHelper.COL_SUB_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, DatabaseHelper.COL_SUB_NAME + " ASC");
        if (c.moveToFirst()) {
            do { list.add(cursorToSubject(c)); } while (c.moveToNext());
        }
        c.close();
        db.close();
        return list;
    }

    public Subject findById(int id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_SUBJECTS, null,
                DatabaseHelper.COL_SUB_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        Subject s = null;
        if (c.moveToFirst()) s = cursorToSubject(c);
        c.close();
        db.close();
        return s;
    }

    public int update(Subject s) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_SUB_NAME, s.getName());
        cv.put(DatabaseHelper.COL_SUB_CODE, s.getCode());
        cv.put(DatabaseHelper.COL_SUB_TEACHER, s.getTeacher());
        cv.put(DatabaseHelper.COL_SUB_DESC, s.getDescription());
        int rows = db.update(DatabaseHelper.TABLE_SUBJECTS, cv,
                DatabaseHelper.COL_SUB_ID + " = ?",
                new String[]{String.valueOf(s.getId())});
        db.close();
        return rows;
    }

    public int delete(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(DatabaseHelper.TABLE_SUBJECTS,
                DatabaseHelper.COL_SUB_ID + " = ?",
                new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }

    // Vérifie si l'utilisateur a déjà une matière avec ce code
    // (excludeId = id de la matière en cours de modification, ou -1 pour un ajout)
    public boolean codeExists(int userId, String code, int excludeId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_SUBJECTS,
                new String[]{DatabaseHelper.COL_SUB_ID},
                DatabaseHelper.COL_SUB_USER_ID + " = ? AND "
                        + DatabaseHelper.COL_SUB_CODE + " = ? COLLATE NOCASE AND "
                        + DatabaseHelper.COL_SUB_ID + " != ?",
                new String[]{String.valueOf(userId), code, String.valueOf(excludeId)},
                null, null, null);
        boolean exists = c.moveToFirst();
        c.close();
        db.close();
        return exists;
    }

    private Subject cursorToSubject(Cursor c) {
        return new Subject(
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_ID)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_NAME)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_CODE)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_TEACHER)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_DESC)),
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_SUB_USER_ID))
        );
    }
}