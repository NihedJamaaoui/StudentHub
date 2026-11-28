package tn.isims.studenthubtn.tp.studenthub.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "studenthub.db";
    private static final int DB_VERSION = 1;

    // ----- Table users -----
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NOM = "nom";
    public static final String COL_USER_PRENOM = "prenom";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD = "password";

    private static final String CREATE_TABLE_USERS =
            "CREATE TABLE " + TABLE_USERS + " (" +
                    COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_USER_NOM + " TEXT NOT NULL, " +
                    COL_USER_PRENOM + " TEXT NOT NULL, " +
                    COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, " +
                    COL_USER_PASSWORD + " TEXT NOT NULL)";

    // ----- Table subjects -----
    public static final String TABLE_SUBJECTS = "subjects";
    public static final String COL_SUB_ID = "id";
    public static final String COL_SUB_NAME = "name";
    public static final String COL_SUB_CODE = "code";
    public static final String COL_SUB_TEACHER = "teacher";
    public static final String COL_SUB_DESC = "description";
    public static final String COL_SUB_USER_ID = "user_id";

    private static final String CREATE_TABLE_SUBJECTS =
            "CREATE TABLE " + TABLE_SUBJECTS + " (" +
                    COL_SUB_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_SUB_NAME + " TEXT NOT NULL, " +
                    COL_SUB_CODE + " TEXT NOT NULL, " +
                    COL_SUB_TEACHER + " TEXT, " +
                    COL_SUB_DESC + " TEXT, " +
                    COL_SUB_USER_ID + " INTEGER NOT NULL, " +
                    "FOREIGN KEY(" + COL_SUB_USER_ID + ") REFERENCES " +
                    TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USERS);
        db.execSQL(CREATE_TABLE_SUBJECTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SUBJECTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }
}