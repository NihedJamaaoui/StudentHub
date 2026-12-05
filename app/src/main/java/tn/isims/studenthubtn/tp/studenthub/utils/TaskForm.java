package tn.isims.studenthubtn.tp.studenthub.utils;

import android.app.DatePickerDialog;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.Task;

/**
 * Le formulaire d'une tâche (layout_task_form.xml).
 * Utilisé par AddTaskActivity ET EditTaskActivity pour ne pas écrire le code deux fois.
 */
public class TaskForm {

    private final AppCompatActivity activity;
    private final TextInputLayout tilTitle, tilDueDate;
    private final TextInputEditText etTitle, etDueDate, etDescription;
    private final Spinner spinnerSubject;
    private final MaterialCardView cardSubject;
    private final TextView tvSubjectError;
    private final MaterialButtonToggleGroup togglePriority, toggleStatus;

    private final List<Subject> subjects;
    private String dueDateIso = "";      // date choisie, format yyyy-MM-dd
    private String originalDueDate = ""; // date de la tâche avant modification
    private String savedState = "";

    public TaskForm(AppCompatActivity activity, int userId, boolean editMode) {
        this.activity = activity;
        tilTitle = activity.findViewById(R.id.tilTitle);
        tilDueDate = activity.findViewById(R.id.tilDueDate);
        etTitle = activity.findViewById(R.id.etTitle);
        etDueDate = activity.findViewById(R.id.etDueDate);
        etDescription = activity.findViewById(R.id.etTaskDescription);
        spinnerSubject = activity.findViewById(R.id.spinnerSubject);
        cardSubject = activity.findViewById(R.id.cardSubjectSpinner);
        tvSubjectError = activity.findViewById(R.id.tvSubjectError);
        togglePriority = activity.findViewById(R.id.togglePriority);
        toggleStatus = activity.findViewById(R.id.toggleStatus);
        activity.findViewById(R.id.layoutStatus).setVisibility(editMode ? View.VISIBLE : View.GONE);
        if (!editMode) toggleStatus.check(R.id.btnFormStatusTodo);

        // ----- Spinner : 1re ligne = « Choisir une matière », puis les matières de la base -----
        subjects = new SubjectDAO(activity).findByUser(userId);
        List<String> labels = new ArrayList<>();
        labels.add(activity.getString(R.string.task_choose_subject));
        for (Subject s : subjects) labels.add(s.getName() + " (" + s.getCode() + ")");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, R.layout.item_spinner_subject, labels);
        adapter.setDropDownViewResource(R.layout.item_spinner_subject_dropdown);
        spinnerSubject.setAdapter(adapter);
        spinnerSubject.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos > 0) showSubjectError(false);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        // ----- Date limite : DatePickerDialog + raccourcis -----
        View.OnClickListener openPicker = v -> openDatePicker();
        etDueDate.setOnClickListener(openPicker);
        tilDueDate.setEndIconOnClickListener(openPicker);
        activity.findViewById(R.id.chipToday).setOnClickListener(v -> setDueInDays(0));
        activity.findViewById(R.id.chipTomorrow).setOnClickListener(v -> setDueInDays(1));
        activity.findViewById(R.id.chipNextWeek).setOnClickListener(v -> setDueInDays(7));

        UiUtils.clearErrorOnType(tilTitle);
        markSaved();
    }

    public boolean hasSubjects() { return !subjects.isEmpty(); }

    // ----------------------- Valeurs -----------------------

    public String title() { return UiUtils.text(etTitle); }
    public String description() { return UiUtils.text(etDescription); }
    public String dueDate() { return dueDateIso; }

    /** Id de la matière choisie, ou -1 si aucune. */
    public int subjectId() {
        int pos = spinnerSubject.getSelectedItemPosition();
        return pos > 0 ? subjects.get(pos - 1).getId() : -1;
    }

    public String priority() {
        int id = togglePriority.getCheckedButtonId();
        if (id == R.id.btnPriorityHigh) return Task.PRIORITY_HIGH;
        if (id == R.id.btnPriorityLow) return Task.PRIORITY_LOW;
        return Task.PRIORITY_MEDIUM;
    }

    public String status() {
        int id = toggleStatus.getCheckedButtonId();
        if (id == R.id.btnFormStatusDone) return Task.STATUS_DONE;
        if (id == R.id.btnFormStatusProgress) return Task.STATUS_IN_PROGRESS;
        return Task.STATUS_TODO;
    }

    /** Pré-sélectionne une matière (ex. « Ajouter une tâche » depuis le détail d'une matière). */
    public void selectSubject(int subjectId) {
        for (int i = 0; i < subjects.size(); i++) {
            if (subjects.get(i).getId() == subjectId) {
                spinnerSubject.setSelection(i + 1);
                break;
            }
        }
        markSaved();
    }

    /** Remplit le formulaire avec une tâche existante (mode modification). */
    public void fill(Task t) {
        etTitle.setText(t.getTitle());
        etDescription.setText(t.getDescription());
        setDueDate(t.getDueDate());
        originalDueDate = t.getDueDate() == null ? "" : t.getDueDate();
        togglePriority.check(Task.PRIORITY_HIGH.equals(t.getPriority()) ? R.id.btnPriorityHigh
                : Task.PRIORITY_LOW.equals(t.getPriority()) ? R.id.btnPriorityLow : R.id.btnPriorityMedium);
        toggleStatus.check(Task.STATUS_DONE.equals(t.getStatus()) ? R.id.btnFormStatusDone
                : Task.STATUS_IN_PROGRESS.equals(t.getStatus()) ? R.id.btnFormStatusProgress
                : R.id.btnFormStatusTodo);
        selectSubject(t.getSubjectId());
    }

    // ----------------------- Date -----------------------

    private void openDatePicker() {
        Calendar c = TaskUi.parse(dueDateIso);
        if (c == null) c = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(activity,
                (view, year, month, day) -> setDueDate(TaskUi.toIso(year, month, day)),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        // On ne peut pas choisir une date passée (sauf si la tâche avait déjà cette date)
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void setDueInDays(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, days);
        setDueDate(TaskUi.toIso(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)));
    }

    private void setDueDate(String iso) {
        dueDateIso = iso == null ? "" : iso;
        etDueDate.setText(dueDateIso.isEmpty() ? "" : TaskUi.formatDate(activity, dueDateIso));
        tilDueDate.setHelperText(dueDateIso.isEmpty() ? null : TaskUi.relative(activity, dueDateIso));
        tilDueDate.setError(null);
    }

    // ----------------------- Modifications non enregistrées -----------------------

    public void markSaved() { savedState = snapshot(); }

    public boolean hasChanges() { return !snapshot().equals(savedState); }

    private String snapshot() {
        return title() + "|" + description() + "|" + subjectId() + "|" + dueDateIso + "|"
                + priority() + "|" + status();
    }

    // ----------------------- Validation -----------------------

    private void showSubjectError(boolean show) {
        tvSubjectError.setVisibility(show ? View.VISIBLE : View.GONE);
        cardSubject.setStrokeColor(ContextCompat.getColor(activity,
                show ? R.color.sh_error : R.color.sh_outline));
    }

    /** Vérifie les champs et affiche les erreurs sous les champs concernés. */
    public boolean validate() {
        View firstError = null;

        if (title().isEmpty()) {
            tilTitle.setError(activity.getString(R.string.error_task_title_required));
            firstError = etTitle;
        }
        if (subjectId() == -1) {
            showSubjectError(true);
            if (firstError == null) firstError = spinnerSubject;
        }
        if (dueDateIso.isEmpty() || TaskUi.parse(dueDateIso) == null) {
            tilDueDate.setError(activity.getString(R.string.error_task_date_required));
            if (firstError == null) firstError = etDueDate;
        } else if (TaskUi.daysUntil(dueDateIso) < 0 && !dueDateIso.equals(originalDueDate)) {
            // Une nouvelle date ne peut pas être dans le passé
            tilDueDate.setError(activity.getString(R.string.error_task_date_past));
            if (firstError == null) firstError = etDueDate;
        }

        if (firstError != null) {
            firstError.requestFocus();
            return false;
        }
        return true;
    }
}
