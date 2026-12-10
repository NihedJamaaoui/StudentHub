package tn.isims.studenthubtn.tp.studenthub.utils;

import java.util.regex.Pattern;

/**
 * Règles de validation des données saisies (TP 8 — Axes 2 et 5).
 * Regroupées dans une seule classe, en Java pur, pour être réutilisées par tous les
 * formulaires et vérifiées par des tests unitaires (ValidatorTest).
 */
public final class Validator {

    private Validator() {}

    public static final int PASSWORD_MIN_LENGTH = 8;
    public static final int NAME_MAX_LENGTH = 40;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** Niveaux de robustesse d'un mot de passe. */
    public static final int STRENGTH_WEAK = 0, STRENGTH_FAIR = 1, STRENGTH_GOOD = 2, STRENGTH_STRONG = 3;

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /** Nom ou prénom : non vide, 40 caractères maximum, lettres, espaces, tirets et apostrophes. */
    public static boolean isValidName(String name) {
        if (name == null) return false;
        String n = name.trim();
        return !n.isEmpty() && n.length() <= NAME_MAX_LENGTH && n.matches("[\\p{L} '\\-]+");
    }

    /** Règle des nouveaux mots de passe : 8 caractères minimum, au moins une lettre et un chiffre. */
    public static boolean isStrongEnough(String password) {
        return password != null && password.length() >= PASSWORD_MIN_LENGTH
                && password.matches(".*[A-Za-z].*") && password.matches(".*\\d.*");
    }

    /** Robustesse de 0 (faible) à 3 (fort), pour l'indicateur affiché pendant la saisie. */
    public static int passwordStrength(String password) {
        if (password == null || password.length() < PASSWORD_MIN_LENGTH) return STRENGTH_WEAK;
        int score = 0;
        if (password.matches(".*[a-z].*") && password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*\\d.*")) score++;
        if (password.matches(".*[^A-Za-z0-9].*")) score++;
        if (password.length() >= 12) score++;
        if (!isStrongEnough(password)) return STRENGTH_WEAK;
        return Math.min(STRENGTH_STRONG, Math.max(STRENGTH_FAIR, score));
    }
}
