package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/** Détails d'une tâche (Exercice 6) : statut (Ex. 7), modification et suppression (Ex. 8). */
public class TaskDetailsActivity extends AppCompatActivity {

    private TaskDAO dao;
    private Task task;
    private int taskId, userId;
    private boolean updatingToggle = false;

    private TextView tvSubject, tvTitle, tvOverdue, tvDue, tvDueHint, tvPriority, tvPriorityHint, tvDescription;
    private ImageView ivPriority;
    private MaterialButtonToggleGroup toggleStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_details);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_tasks);

        dao = new TaskDAO(this);
        userId = new SessionManager(this).getUserId();
        taskId = getIntent().getIntExtra("task_id", -1);

        tvSubject = findViewById(R.id.tvDetailSubject);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvOverdue = findViewById(R.id.tvDetailOverdue);
        tvDue = findViewById(R.id.tvDetailDue);
        tvDueHint = findViewById(R.id.tvDetailDueHint);
        tvPriority = findViewById(R.id.tvDetailPriority);
        tvPriorityHint = findViewById(R.id.tvDetailPriorityHint);
        ivPriority = findViewById(R.id.cardPriorityIcon);
        tvDescription = findViewById(R.id.tvDetailDescription);
        toggleStatus = findViewById(R.id.toggleDetailStatus);

        toggleStatus.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || updatingToggle || task == null) return;
            String status = checkedId == R.id.btnStatusDone ? Task.STATUS_DONE
                    : checkedId == R.id.btnStatusProgress ? Task.STATUS_IN_PROGRESS : Task.STATUS_TODO;
            if (!status.equals(task.getStatus())) changeStatus(status);
        });

        tvSubject.setOnClickListener(v -> {
            Intent i = new Intent(this, SubjectDetailsActivity.class);
            i.putExtra("subject_id", task.getSubjectId());
            startActivity(i);
        });
        findViewById(R.id.btnEditTask).setOnClickListener(v -> {
            Intent i = new Intent(this, EditTaskActivity.class);
            i.putExtra("task_id", taskId);
            startActivity(i);
        });
        findViewById(R.id.btnDeleteTask).setOnClickListener(v -> confirmDelete());
    }

    // Recharge à chaque affichage (par exemple après une modification)
    @Override
    protected void onResume() {
        super.onResume();
        task = dao.findById(taskId, userId);
        if (task == null) { finish(); return; }
        refresh();
    }

    private void refresh() {
        tvSubject.setText(task.getSubjectCode() == null ? task.getSubjectName()
                : task.getSubjectCode() + " · " + task.getSubjectName());
        tvTitle.setText(task.getTitle());
        tvOverdue.setVisibility(TaskUi.isOverdue(task) ? View.VISIBLE : View.GONE);

        tvDue.setText(TaskUi.formatDate(this, task.getDueDate()));
        tvDueHint.setText(task.isDone() ? getString(R.string.status_done) : TaskUi.relative(this, task.getDueDate()));
        tvDueHint.setTextColor(ContextCompat.getColor(this,
                TaskUi.isOverdue(task) ? R.color.sh_error : R.color.sh_on_surface_variant));

        int[] pc = TaskUi.priorityColors(task.getPriority());
        tvPriority.setText(TaskUi.priorityLabel(this, task.getPriority()));
        tvPriority.setTextColor(ContextCompat.getColor(this, pc[1]));
        ivPriority.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, pc[1])));
        ((View) ivPriority.getParent()).setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, pc[0])));
        tvPriorityHint.setVisibility(View.GONE);

        String desc = task.getDescription();
        boolean noDesc = desc == null || desc.trim().isEmpty();
        tvDescription.setText(noDesc ? getString(R.string.no_description) : desc);
        tvDescription.setAlpha(noDesc ? 0.6f : 1f);

        updatingToggle = true;
        toggleStatus.check(task.isDone() ? R.id.btnStatusDone
                : Task.STATUS_IN_PROGRESS.equals(task.getStatus()) ? R.id.btnStatusProgress : R.id.btnStatusTodo);
        updatingToggle = false;
    }

    /** Ex. 7 : mise à jour SQLite, actualisation de l'écran, message de confirmation. */
    private void changeStatus(String status) {
        if (dao.updateStatus(taskId, userId, status) > 0) {
            task.setStatus(status);
            refresh();
            Snackbar.make(findViewById(R.id.rootTaskDetails),
                    getString(R.string.task_status_changed, TaskUi.statusLabel(this, status)),
                    Snackbar.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.task_status_error, Toast.LENGTH_SHORT).show();
            refresh();
        }
    }

    /** Ex. 8 : confirmation « Annuler / Supprimer ». */
    private void confirmDelete() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_task_title)
                .setMessage(getString(R.string.delete_task_message, task.getTitle()))
                .setIcon(R.drawable.ic_delete)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_button, (d, w) -> {
                    if (dao.delete(taskId, userId) > 0) {
                        Toast.makeText(this, R.string.task_deleted_success, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, R.string.task_deleted_error, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.sh_error));
    }
}
