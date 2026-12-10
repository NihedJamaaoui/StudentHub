package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskForm;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

/** Modification d'une tâche (Exercice 6) : même formulaire que l'ajout, pré-rempli. */
public class EditTaskActivity extends AppCompatActivity {

    private TaskForm form;
    private TaskDAO dao;
    private Task task;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_task);

        int userId = new SessionManager(this).getUserId();
        dao = new TaskDAO(this);
        task = dao.findById(getIntent().getIntExtra("task_id", -1), userId);
        if (task == null) { finish(); return; }

        form = new TaskForm(this, userId, true);
        form.fill(task);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_tasks);
        findViewById(R.id.btnSaveTask).setOnClickListener(v -> save());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (form.hasChanges()) confirmDiscard();
                else finish();
            }
        });
    }

    private void save() {
        if (!form.hasChanges()) { finish(); return; }
        if (!form.validate()) {
            Toast.makeText(this, R.string.error_form_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        task.setTitle(form.title());
        task.setDescription(form.description());
        task.setSubjectId(form.subjectId());
        task.setDueDate(form.dueDate());
        task.setPriority(form.priority());
        task.setStatus(form.status());

        if (dao.update(task) > 0) {
            UiUtils.hideKeyboard(this);
            Toast.makeText(this, R.string.task_updated_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.task_updated_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDiscard() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_message)
                .setNegativeButton(R.string.keep_editing, null)
                .setPositiveButton(R.string.discard, (d, w) -> finish())
                .show();
    }
}
