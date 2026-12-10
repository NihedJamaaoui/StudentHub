package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.dao.GradeDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.model.Grade;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeCalculator;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeUi;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

public class SubjectDetailsActivity extends AppCompatActivity {

    private SubjectDAO dao;
    private Subject subject;
    private int subjectId;
    private TextView tvName, tvCode, tvTeacher, tvDescription, tvSubjectTasks;
    private TaskDAO taskDAO;
    private int userId;
    private int taskCount;
    private GradeDAO gradeDAO;
    private TextView tvSubjectAverage;
    private LinearLayout layoutGrades;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subject_details);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_subjects);

        dao = new SubjectDAO(this);
        subjectId = getIntent().getIntExtra("subject_id", -1);

        tvName = findViewById(R.id.tvName);
        tvCode = findViewById(R.id.tvCode);
        tvTeacher = findViewById(R.id.tvTeacher);
        tvDescription = findViewById(R.id.tvDescription);

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent i = new Intent(this, EditSubjectActivity.class);
            i.putExtra("subject_id", subjectId);
            startActivity(i);
        });
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());

        // Tâches de cette matière (TP 7)
        taskDAO = new TaskDAO(this);
        userId = new SessionManager(this).getUserId();
        tvSubjectTasks = findViewById(R.id.tvSubjectTasks);
        findViewById(R.id.btnSubjectSeeTasks).setOnClickListener(v -> {
            Intent i = new Intent(this, TasksActivity.class);
            i.putExtra("subject_id", subjectId);
            startActivity(i);
        });
        findViewById(R.id.btnSubjectAddTask).setOnClickListener(v -> {
            Intent i = new Intent(this, AddTaskActivity.class);
            i.putExtra("subject_id", subjectId);
            startActivity(i);
        });

        // Notes de cette matière (TP 8, v2.1)
        gradeDAO = new GradeDAO(this);
        tvSubjectAverage = findViewById(R.id.tvSubjectAverage);
        layoutGrades = findViewById(R.id.layoutGrades);
        findViewById(R.id.btnAddGrade).setOnClickListener(v ->
                GradeUi.showAddDialog(this, subjectId, userId, this::refreshGrades));
    }

    // Recharge les infos a chaque affichage (par exemple apres une modification)
    @Override
    protected void onResume() {
        super.onResume();
        subject = dao.findById(subjectId, userId);
        if (subject == null) { finish(); return; }
        refresh();
    }

    private void refresh() {
        tvName.setText(subject.getName());
        tvCode.setText(subject.getCode());

        String teacher = subject.getTeacher();
        boolean noTeacher = teacher == null || teacher.trim().isEmpty();
        tvTeacher.setText(noTeacher ? getString(R.string.no_teacher) : teacher);
        tvTeacher.setAlpha(noTeacher ? 0.6f : 1f);

        String desc = subject.getDescription();
        boolean noDesc = desc == null || desc.trim().isEmpty();
        tvDescription.setText(noDesc ? getString(R.string.no_description) : desc);
        tvDescription.setAlpha(noDesc ? 0.6f : 1f);

        taskCount = taskDAO.countBySubject(subjectId);
        tvSubjectTasks.setText(taskCount == 0 ? getString(R.string.tasks_placeholder)
                : getResources().getQuantityString(R.plurals.tasks_count_plural, taskCount, taskCount));

        refreshGrades();
    }

    /** Affiche la moyenne pondérée de la matière et la liste de ses notes. */
    private void refreshGrades() {
        List<Grade> grades = gradeDAO.findBySubject(subjectId, userId);
        double avg = GradeCalculator.weightedAverage(grades);
        tvSubjectAverage.setText(GradeUi.summary(this, avg));
        tvSubjectAverage.setTextColor(GradeUi.mentionColor(this, avg));

        layoutGrades.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Grade g : grades) {
            View row = inflater.inflate(R.layout.item_grade, layoutGrades, false);
            ((TextView) row.findViewById(R.id.tvGradeLabel)).setText(g.getLabel());
            ((TextView) row.findViewById(R.id.tvGradeMeta)).setText(getString(R.string.grade_meta,
                    GradeUi.format(this, g.getCoefficient()), TaskUi.formatDate(this, g.getDate())));
            TextView tvValue = row.findViewById(R.id.tvGradeValue);
            tvValue.setText(getString(R.string.grades_average_value, GradeUi.format(this, g.getValueOn20())));
            tvValue.setTextColor(GradeUi.mentionColor(this, g.getValueOn20()));
            row.findViewById(R.id.btnDeleteGrade).setOnClickListener(v -> confirmDeleteGrade(g));
            layoutGrades.addView(row);
        }
    }

    private void confirmDeleteGrade(Grade g) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.grade_delete)
                .setMessage(getString(R.string.grade_delete_message, g.getLabel()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_button, (d, w) -> {
                    if (gradeDAO.delete(g.getId(), userId) > 0) {
                        Toast.makeText(this, R.string.grade_deleted, Toast.LENGTH_SHORT).show();
                        refreshGrades();
                    }
                })
                .show();
    }

    private void confirmDelete() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_subject_title)
                .setMessage(taskCount == 0
                        ? getString(R.string.delete_subject_message_named, subject.getName())
                        : getString(R.string.delete_subject_message_named, subject.getName()) + "\n\n"
                        + getResources().getQuantityString(R.plurals.delete_subject_tasks_warning, taskCount, taskCount))
                .setIcon(R.drawable.ic_delete)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_button, (d, w) -> {
                    if (dao.delete(subjectId, userId) > 0) {
                        Toast.makeText(this, R.string.subject_deleted_success, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, R.string.subject_deleted_error, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();

        // Le bouton "Supprimer" est en rouge pour bien montrer le danger
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.sh_error));
    }
}
