package tn.isims.studenthubtn.tp.studenthub.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import tn.isims.studenthubtn.tp.studenthub.db.DatabaseHelper;
import tn.isims.studenthubtn.tp.studenthub.model.User;

public class UserDAO {
    private final DatabaseHelper helper;

    public UserDAO(Context context) {
        helper = new DatabaseHelper(context);
    }

    // Vérifie si un email est déjà utilisé
    public boolean emailExists(String email) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_USERS,
                new String[]{DatabaseHelper.COL_USER_ID},
                DatabaseHelper.COL_USER_EMAIL + " = ? COLLATE NOCASE",
                new String[]{email}, null, null, null);
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    // Inscription : retourne l'id du nouvel utilisateur, ou -1 en cas d'erreur
    public long register(User u) {
        ContentValues v = new ContentValues();
        v.put(DatabaseHelper.COL_USER_NOM, u.getNom());
        v.put(DatabaseHelper.COL_USER_PRENOM, u.getPrenom());
        v.put(DatabaseHelper.COL_USER_EMAIL, u.getEmail());
        v.put(DatabaseHelper.COL_USER_PASSWORD, u.getPassword());
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_USERS, null, v);
    }

    // Connexion : retourne l'utilisateur, ou null si incorrect
    public User login(String email, String password) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_USERS, null,
                DatabaseHelper.COL_USER_EMAIL + " = ? COLLATE NOCASE AND "
                        + DatabaseHelper.COL_USER_PASSWORD + " = ?",
                new String[]{email, password}, null, null, null);
        User u = c.moveToFirst() ? cursorToUser(c) : null;
        c.close();
        return u;
    }

    // Retrouve un utilisateur grâce à son id (pour afficher son prénom sur l'accueil)
    public User findById(int id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_USERS, null,
                DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        User u = c.moveToFirst() ? cursorToUser(c) : null;
        c.close();
        return u;
    }

    private User cursorToUser(Cursor c) {
        return new User(
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_ID)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_NOM)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PRENOM)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_EMAIL)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PASSWORD)));
    }
}
