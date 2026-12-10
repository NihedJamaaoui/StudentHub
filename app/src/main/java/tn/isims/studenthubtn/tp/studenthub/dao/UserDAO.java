package tn.isims.studenthubtn.tp.studenthub.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import tn.isims.studenthubtn.tp.studenthub.db.DatabaseHelper;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.PasswordUtils;

public class UserDAO {
    private final DatabaseHelper helper;

    public UserDAO(Context context) {
        helper = DatabaseHelper.getInstance(context);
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
        v.put(DatabaseHelper.COL_USER_PASSWORD, PasswordUtils.hash(u.getPassword()));
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_USERS, null, v);
    }

    // Connexion : retourne l'utilisateur, ou null si incorrect.
    // Le mot de passe n'est plus comparé dans la requête SQL : il est vérifié avec son empreinte.
    public User login(String email, String password) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DatabaseHelper.TABLE_USERS, null,
                DatabaseHelper.COL_USER_EMAIL + " = ? COLLATE NOCASE",
                new String[]{email}, null, null, null);
        User u = c.moveToFirst() ? cursorToUser(c) : null;
        c.close();
        if (u == null || !PasswordUtils.verify(password, u.getPassword())) return null;

        // Ancien format (clair ou SHA-256) : on le convertit au format PBKDF2 actuel
        if (PasswordUtils.needsRehash(u.getPassword())) updatePassword(u.getId(), password);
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

    // ===================== Gestion du compte (Mon profil) =====================

    /** Vérifie le mot de passe actuel (avant un changement de mot de passe ou une suppression). */
    public boolean checkPassword(int userId, String password) {
        User u = findById(userId);
        return u != null && PasswordUtils.verify(password, u.getPassword());
    }

    public boolean updateName(int userId, String nom, String prenom) {
        ContentValues v = new ContentValues();
        v.put(DatabaseHelper.COL_USER_NOM, nom);
        v.put(DatabaseHelper.COL_USER_PRENOM, prenom);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, v,
                DatabaseHelper.COL_USER_ID + " = ?", new String[]{String.valueOf(userId)}) > 0;
    }

    public boolean updatePassword(int userId, String newPassword) {
        ContentValues v = new ContentValues();
        v.put(DatabaseHelper.COL_USER_PASSWORD, PasswordUtils.hash(newPassword));
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, v,
                DatabaseHelper.COL_USER_ID + " = ?", new String[]{String.valueOf(userId)}) > 0;
    }

    /** Supprime le compte : ses matières et ses tâches partent avec lui (ON DELETE CASCADE). */
    public boolean delete(int userId) {
        return helper.getWritableDatabase().delete(DatabaseHelper.TABLE_USERS,
                DatabaseHelper.COL_USER_ID + " = ?", new String[]{String.valueOf(userId)}) > 0;
    }
}
