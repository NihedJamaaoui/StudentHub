package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.content.Intent;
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

/** Ajout d'une tâche (Exercice 4). Extra facultatif « subject_id » : matière pré-sélectionnée. */
public class AddTaskActivity extends AppCompatActivity {

    private TaskForm form;
    private TaskDAO dao;
    private int userId;
    private boolean askedForSubject = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = new SessionManager(this).getUserId();
        if (userId == -1) { finish(); return; }
        setContentView(R.layout.activity_add_task);

        dao = new TaskDAO(this);
        createForm();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_tasks);
        findViewById(R.id.btnAddTask).setOnClickListener(v -> addTask());

        // Retour : si l'utilisateur a commencé à remplir, on lui demande confirmation
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (form.hasChanges()) confirmDiscard();
                else finish();
            }
        });
    }

    private void createForm() {
        form = new TaskForm(this, userId, false);
        int subjectId = getIntent().getIntExtra("subject_id", -1);
        if (subjectId != -1) form.selectSubject(subjectId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Prévention des erreurs : impossible de créer une tâche sans matière
        if (!form.hasSubjects()) {
            if (askedForSubject) {
                // Retour de l'écran « Ajouter une matière » : on recharge la liste
                createForm();
                if (form.hasSubjects()) return;
            }
            showNoSubjectDialog();
        }
    }

    private void showNoSubjectDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.no_subject_for_task_title)
                .setMessage(R.string.no_subject_for_task_message)
                .setIcon(R.drawable.ic_book)
                .setCancelable(false)
                .setNegativeButton(R.string.cancel, (d, w) -> finish())
                .setPositiveButton(R.string.add_subject_title, (d, w) -> {
                    askedForSubject = true;
                    startActivity(new Intent(this, AddSubjectActivity.class));
                })
                .show();
    }

    private void addTask() {
        if (!form.validate()) {
            Toast.makeText(this, R.string.error_form_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        Task t = new Task(form.title(), form.description(), form.dueDate(), form.priority(),
                Task.STATUS_TODO, form.subjectId(), userId);
        long id = dao.insert(t);
        if (id > 0) {
            UiUtils.hideKeyboard(this);
            Toast.makeText(this, R.string.task_added_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.task_added_error, Toast.LENGTH_SHORT).show();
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
