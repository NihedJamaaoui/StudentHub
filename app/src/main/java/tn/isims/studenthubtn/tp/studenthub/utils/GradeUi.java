package tn.isims.studenthubtn.tp.studenthub.utils;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.dao.GradeDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Grade;

/** Affichage des notes (format, mention, couleur) et fenêtre « Ajouter une note ». */
public final class GradeUi {

    private GradeUi() {}

    /** 14.25 -> « 14,25 » en français, « 14.25 » en anglais ; 15.0 -> « 15 ». */
    public static String format(Context ctx, double value) {
        Locale locale = UiUtils.currentLocale(ctx);
        if (value == Math.rint(value)) return String.format(locale, "%.0f", value);
        return String.format(locale, "%.2f", value);
    }

    public static String mentionLabel(Context ctx, GradeCalculator.Mention m) {
        if (m == null) return "";
        switch (m) {
            case TRES_BIEN: return ctx.getString(R.string.mention_tres_bien);
            case BIEN: return ctx.getString(R.string.mention_bien);
            case ASSEZ_BIEN: return ctx.getString(R.string.mention_assez_bien);
            case PASSABLE: return ctx.getString(R.string.mention_passable);
            default: return ctx.getString(R.string.mention_insuffisant);
        }
    }

    /** Vert si bonne moyenne, orange si moyenne juste, rouge si insuffisante. */
    public static int mentionColor(Context ctx, double average) {
        GradeCalculator.Mention m = GradeCalculator.mention(average);
        int res;
        if (m == null) res = R.color.sh_on_surface_variant;
        else if (m == GradeCalculator.Mention.TRES_BIEN || m == GradeCalculator.Mention.BIEN) res = R.color.sh_status_done;
        else if (m == GradeCalculator.Mention.INSUFFISANT) res = R.color.sh_priority_high;
        else res = R.color.sh_priority_medium;
        return ContextCompat.getColor(ctx, res);
    }

    /** « 14,25/20 · Bien », ou « Aucune note » s'il n'y a pas encore de note. */
    public static String summary(Context ctx, double average) {
        if (Double.isNaN(average)) return ctx.getString(R.string.grades_none);
        return ctx.getString(R.string.grades_average_value, format(ctx, average))
                + " · " + mentionLabel(ctx, GradeCalculator.mention(average));
    }

    /**
     * Fenêtre d'ajout d'une note. La fenêtre ne se ferme que si la saisie est correcte :
     * intitulé obligatoire, note entre 0 et 20, coefficient entre 0 (exclu) et 10.
     */
    public static void showAddDialog(Activity activity, int subjectId, int userId, Runnable onSaved) {
        View view = activity.getLayoutInflater().inflate(R.layout.dialog_add_grade, null);
        TextInputLayout tilLabel = view.findViewById(R.id.tilGradeLabel);
        TextInputLayout tilValue = view.findViewById(R.id.tilGradeValue);
        TextInputLayout tilCoef = view.findViewById(R.id.tilGradeCoef);
        TextInputEditText etLabel = view.findViewById(R.id.etGradeLabel);
        TextInputEditText etValue = view.findViewById(R.id.etGradeValue);
        TextInputEditText etCoef = view.findViewById(R.id.etGradeCoef);
        UiUtils.clearErrorOnType(tilLabel);
        UiUtils.clearErrorOnType(tilValue);
        UiUtils.clearErrorOnType(tilCoef);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.grade_add_title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_button, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String label = UiUtils.text(etLabel);
            Double value = GradeCalculator.parse(UiUtils.text(etValue));
            String coefText = UiUtils.text(etCoef);
            Double coef = coefText.isEmpty() ? Double.valueOf(1.0) : GradeCalculator.parse(coefText);

            boolean ok = true;
            if (label.isEmpty()) {
                tilLabel.setError(activity.getString(R.string.error_required));
                ok = false;
            } else if (label.length() > 40) {
                tilLabel.setError(activity.getString(R.string.error_grade_label_long));
                ok = false;
            }
            if (!GradeCalculator.isValidValue(value, Grade.DEFAULT_MAX)) {
                tilValue.setError(activity.getString(R.string.error_grade_value));
                ok = false;
            }
            if (!GradeCalculator.isValidCoefficient(coef)) {
                tilCoef.setError(activity.getString(R.string.error_grade_coef));
                ok = false;
            }
            if (!ok) return;

            Grade g = new Grade(label, value, coef, TaskUi.todayIso(), subjectId, userId);
            if (new GradeDAO(activity).insert(g) > 0) {
                Toast.makeText(activity, R.string.grade_added, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                if (onSaved != null) onSaved.run();
            } else {
                Toast.makeText(activity, R.string.grade_error, Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.show();
    }
}
