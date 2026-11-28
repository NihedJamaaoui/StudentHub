package tn.isims.studenthubtn.tp.studenthub.utils;

import android.app.Activity;
import android.text.InputFilter;
import android.view.View;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;

/**
 * Le formulaire d'une matiere (layout_subject_form.xml).
 * Utilise par AddSubjectActivity ET EditSubjectActivity pour ne pas ecrire le code deux fois.
 */
public class SubjectForm {

    private final Activity activity;
    private final TextInputLayout tilName, tilCode;
    private final TextInputEditText etName, etCode, etTeacher, etDescription;
    private String savedState = "";

    public SubjectForm(Activity activity) {
        this.activity = activity;
        tilName = activity.findViewById(R.id.tilName);
        tilCode = activity.findViewById(R.id.tilCode);
        etName = activity.findViewById(R.id.etName);
        etCode = activity.findViewById(R.id.etCode);
        etTeacher = activity.findViewById(R.id.etTeacher);
        etDescription = activity.findViewById(R.id.etDescription);

        // Le code est toujours ecrit en MAJUSCULES (15 caracteres max)
        etCode.setFilters(new InputFilter[]{
                new InputFilter.AllCaps(), new InputFilter.LengthFilter(15)});

        UiUtils.clearErrorOnType(tilName);
        UiUtils.clearErrorOnType(tilCode);
        markSaved();
    }

    public String name() { return UiUtils.text(etName); }
    public String code() { return UiUtils.text(etCode); }
    public String teacher() { return UiUtils.text(etTeacher); }
    public String description() { return UiUtils.text(etDescription); }

    /** Remplit le formulaire avec une matiere existante (mode modification). */
    public void fill(Subject s) {
        etName.setText(s.getName());
        etCode.setText(s.getCode());
        etTeacher.setText(s.getTeacher());
        etDescription.setText(s.getDescription());
        markSaved();
    }

    /** Memorise l'etat actuel : sert a savoir si l'utilisateur a modifie quelque chose. */
    public void markSaved() { savedState = snapshot(); }

    /** true si l'utilisateur a change au moins un champ. */
    public boolean hasChanges() { return !snapshot().equals(savedState); }

    private String snapshot() {
        return name() + "|" + code() + "|" + teacher() + "|" + description();
    }

    /**
     * Verifie les champs et affiche les erreurs sous les champs concernes.
     * @param excludeId id de la matiere modifiee (ou -1 pour un ajout)
     * @return true si tout est correct
     */
    public boolean validate(SubjectDAO dao, int userId, int excludeId) {
        View firstError = null;

        if (name().isEmpty()) {
            tilName.setError(activity.getString(R.string.error_subject_name_required));
            firstError = etName;
        }
        if (code().isEmpty()) {
            tilCode.setError(activity.getString(R.string.error_subject_code_required));
            if (firstError == null) firstError = etCode;
        } else if (dao.codeExists(userId, code(), excludeId)) {
            tilCode.setError(activity.getString(R.string.error_code_exists));
            if (firstError == null) firstError = etCode;
        }

        if (firstError != null) {
            firstError.requestFocus();
            return false;
        }
        return true;
    }
}
