package tn.isims.studenthubtn.tp.studenthub.utils;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.R;

/** Petites fonctions utiles pour l'interface, partagees par tous les ecrans. */
public final class UiUtils {

    private UiUtils() {}

    /** Texte d'un champ, sans espaces au debut et a la fin (jamais null). */
    public static String text(EditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    /** Efface le message d'erreur d'un champ des que l'utilisateur recommence a ecrire. */
    public static void clearErrorOnType(TextInputLayout til) {
        EditText et = til.getEditText();
        if (et == null) return;
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (til.getError() != null) til.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    /** Ferme le clavier. */
    public static void hideKeyboard(Activity activity) {
        View v = activity.getCurrentFocus();
        if (v == null) return;
        InputMethodManager imm =
                (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    /** Langue actuellement affichee ("fr" ou "en"). */
    public static Locale currentLocale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    /**
     * Ouvre une fenêtre où l'utilisateur CHOISIT la langue (Français / English).
     * La langue choisie est mémorisée par Android et appliquée à toute l'application.
     */
    public static void showLanguageDialog(Context context) {
        String[] codes = {"fr", "en"};
        String[] names = {context.getString(R.string.language_french), context.getString(R.string.language_english)};
        String current = currentLocale(context).getLanguage();
        int checked = "en".equals(current) ? 1 : 0;

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.choose_language)
                .setIcon(R.drawable.ic_language)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (!codes[which].equals(current)) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(codes[which]));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Nom de la langue actuelle, affiché sous « Langue » dans le profil. */
    public static String currentLanguageName(Context context) {
        return "en".equals(currentLocale(context).getLanguage())
                ? context.getString(R.string.language_english)
                : context.getString(R.string.language_french);
    }

    /**
     * Deux lettres a afficher dans une pastille.
     * "DEV-MOB" -> "DM", "BDD" -> "BD", "Java" -> "JA"
     */
    public static String initials(String text) {
        if (text == null || text.trim().isEmpty()) return "?";
        String[] parts = text.trim().split("[^\\p{L}\\p{N}]+");
        StringBuilder sb = new StringBuilder();
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            sb.append(parts[0].charAt(0)).append(parts[1].charAt(0));
        } else {
            String clean = text.trim().replaceAll("[^\\p{L}\\p{N}]", "");
            if (clean.isEmpty()) return "?";
            sb.append(clean, 0, Math.min(2, clean.length()));
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }
}
