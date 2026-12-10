package tn.isims.studenthubtn.tp.studenthub.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "studenthub.db";

    /*
     * Historique des versions :
     *  1 -> tables users et subjects (TP 5 et 6)
     *  2 -> ajout de la table tasks (TP 7)
     *  3 -> ajout de la table grades (notes) + index de performance (TP 8, v2.1)
     * Augmenter la version fait appeler onUpgrade() sur les téléphones qui ont déjà la base.
     */
    private static final int DB_VERSION = 3;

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

    // ----- Table tasks (TP 7) -----
    public static final String TABLE_TASKS = "tasks";
    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_DESC = "description";
    public static final String COL_TASK_DUE_DATE = "due_date";
    public static final String COL_TASK_PRIORITY = "priority";
    public static final String COL_TASK_STATUS = "status";
    public static final String COL_TASK_SUBJECT_ID = "subject_id";
    public static final String COL_TASK_USER_ID = "user_id";

    private static final String CREATE_TABLE_TASKS =
            "CREATE TABLE IF NOT EXISTS " + TABLE_TASKS + " (" +
                    COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_TASK_TITLE + " TEXT NOT NULL, " +
                    COL_TASK_DESC + " TEXT, " +
                    COL_TASK_DUE_DATE + " TEXT, " +
                    COL_TASK_PRIORITY + " TEXT, " +
                    COL_TASK_STATUS + " TEXT, " +
                    COL_TASK_SUBJECT_ID + " INTEGER NOT NULL, " +
                    COL_TASK_USER_ID + " INTEGER NOT NULL, " +
                    // Supprimer une matière (ou un compte) supprime aussi ses tâches
                    "FOREIGN KEY(" + COL_TASK_SUBJECT_ID + ") REFERENCES " +
                    TABLE_SUBJECTS + "(" + COL_SUB_ID + ") ON DELETE CASCADE, " +
                    "FOREIGN KEY(" + COL_TASK_USER_ID + ") REFERENCES " +
                    TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)";

    // Index : accélère « toutes les tâches d'un utilisateur » et « d'une matière »
    private static final String CREATE_INDEX_TASKS_USER =
            "CREATE INDEX IF NOT EXISTS idx_tasks_user ON " + TABLE_TASKS + "(" + COL_TASK_USER_ID + ")";
    private static final String CREATE_INDEX_TASKS_SUBJECT =
            "CREATE INDEX IF NOT EXISTS idx_tasks_subject ON " + TABLE_TASKS + "(" + COL_TASK_SUBJECT_ID + ")";

    // ----- Table grades (TP 8, v2.1) : les notes de chaque matière -----
    public static final String TABLE_GRADES = "grades";
    public static final String COL_GRADE_ID = "id";
    public static final String COL_GRADE_LABEL = "label";
    public static final String COL_GRADE_VALUE = "value";
    public static final String COL_GRADE_MAX = "max_value";
    public static final String COL_GRADE_COEF = "coefficient";
    public static final String COL_GRADE_DATE = "created_at";
    public static final String COL_GRADE_SUBJECT_ID = "subject_id";
    public static final String COL_GRADE_USER_ID = "user_id";

    private static final String CREATE_TABLE_GRADES =
            "CREATE TABLE IF NOT EXISTS " + TABLE_GRADES + " (" +
                    COL_GRADE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_GRADE_LABEL + " TEXT NOT NULL, " +
                    COL_GRADE_VALUE + " REAL NOT NULL, " +
                    COL_GRADE_MAX + " REAL NOT NULL DEFAULT 20, " +
                    COL_GRADE_COEF + " REAL NOT NULL DEFAULT 1, " +
                    COL_GRADE_DATE + " TEXT, " +
                    COL_GRADE_SUBJECT_ID + " INTEGER NOT NULL, " +
                    COL_GRADE_USER_ID + " INTEGER NOT NULL, " +
                    // Supprimer une matière (ou un compte) supprime aussi ses notes
                    "FOREIGN KEY(" + COL_GRADE_SUBJECT_ID + ") REFERENCES " +
                    TABLE_SUBJECTS + "(" + COL_SUB_ID + ") ON DELETE CASCADE, " +
                    "FOREIGN KEY(" + COL_GRADE_USER_ID + ") REFERENCES " +
                    TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)";

    // Index (performance) : les listes filtrent toujours par user_id ou subject_id
    private static final String CREATE_INDEX_GRADES_SUBJECT =
            "CREATE INDEX IF NOT EXISTS idx_grades_subject ON " + TABLE_GRADES + "(" + COL_GRADE_SUBJECT_ID + ")";
    private static final String CREATE_INDEX_GRADES_USER =
            "CREATE INDEX IF NOT EXISTS idx_grades_user ON " + TABLE_GRADES + "(" + COL_GRADE_USER_ID + ")";
    private static final String CREATE_INDEX_SUBJECTS_USER =
            "CREATE INDEX IF NOT EXISTS idx_subjects_user ON " + TABLE_SUBJECTS + "(" + COL_SUB_USER_ID + ")";

    // TP 8 (performance) : une seule instance pour toute l'application.
    // Avant, chaque DAO créait son propre DatabaseHelper et ouvrait/fermait la base
    // à chaque requête ; la connexion est maintenant ouverte une fois et réutilisée.
    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) instance = new DatabaseHelper(context.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** Active les clés étrangères : sans cela, SQLite ignore les ON DELETE CASCADE. */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USERS);
        db.execSQL(CREATE_TABLE_SUBJECTS);
        createTasksTable(db);
        createGradesTable(db);
    }

    /**
     * Mise à jour SANS perte de données : on n'efface plus les tables users et subjects,
     * on ajoute seulement ce qui manque, version par version.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createTasksTable(db);
        }
        if (oldVersion < 3) {
            // v2.1 : on AJOUTE la table des notes et des index ; rien n'est supprimé
            createGradesTable(db);
        }
        // Les prochaines versions s'ajouteront ici : if (oldVersion < 4) { ... }
    }

    private void createTasksTable(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_TASKS);
        db.execSQL(CREATE_INDEX_TASKS_USER);
        db.execSQL(CREATE_INDEX_TASKS_SUBJECT);
    }

    private void createGradesTable(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_GRADES);
        db.execSQL(CREATE_INDEX_GRADES_SUBJECT);
        db.execSQL(CREATE_INDEX_GRADES_USER);
        db.execSQL(CREATE_INDEX_SUBJECTS_USER);
    }
}
