package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.adapter.SubjectAdapter;
import tn.isims.studenthubtn.tp.studenthub.adapter.TaskAdapter;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskStatusMenu;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

/**
 * TP 8 (v2.1) — Recherche globale : un seul champ pour retrouver une matière
 * (nom, code, enseignant) ou une tâche (titre, description).
 * La recherche attend 300 ms après la dernière lettre tapée pour ne pas
 * interroger la base à chaque caractère (optimisation).
 */
public class SearchActivity extends AppCompatActivity {

    private static final int MIN_CHARS = 2;
    private static final long DEBOUNCE_MS = 300;

    private int userId;
    private SubjectDAO subjectDAO;
    private TaskDAO taskDAO;
    private SubjectAdapter subjectAdapter;
    private TaskAdapter taskAdapter;
    private TextView tvSubjectsHeader, tvTasksHeader, tvEmpty;
    private TextInputEditText etSearch;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable searchRunnable = this::runSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_home);

        userId = new SessionManager(this).getUserId();
        subjectDAO = new SubjectDAO(this);
        taskDAO = new TaskDAO(this);

        tvSubjectsHeader = findViewById(R.id.tvSearchSubjectsHeader);
        tvTasksHeader = findViewById(R.id.tvSearchTasksHeader);
        tvEmpty = findViewById(R.id.tvSearchEmpty);
        etSearch = findViewById(R.id.etSearch);

        RecyclerView rvSubjects = findViewById(R.id.rvSearchSubjects);
        rvSubjects.setLayoutManager(new LinearLayoutManager(this));
        subjectAdapter = new SubjectAdapter(null, s -> {
            Intent i = new Intent(this, SubjectDetailsActivity.class);
            i.putExtra("subject_id", s.getId());
            startActivity(i);
        });
        rvSubjects.setAdapter(subjectAdapter);

        RecyclerView rvTasks = findViewById(R.id.rvSearchTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(new TaskAdapter.Listener() {
            @Override public void onClick(Task t) {
                Intent i = new Intent(SearchActivity.this, TaskDetailsActivity.class);
                i.putExtra("task_id", t.getId());
                startActivity(i);
            }
            @Override public void onStatusClick(Task t, View anchor) {
                TaskStatusMenu.show(SearchActivity.this, anchor, t, status -> {
                    taskDAO.updateStatus(t.getId(), userId, status);
                    runSearch();
                });
            }
        });
        rvTasks.setAdapter(taskAdapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                handler.removeCallbacks(searchRunnable);
                handler.postDelayed(searchRunnable, DEBOUNCE_MS);
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                handler.removeCallbacks(searchRunnable);
                runSearch();
                UiUtils.hideKeyboard(this);
                return true;
            }
            return false;
        });
        etSearch.requestFocus();
    }

    // Les résultats restent à jour après une modification (statut changé, tâche supprimée...)
    @Override
    protected void onResume() {
        super.onResume();
        runSearch();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(searchRunnable);
        super.onDestroy();
    }

    private void runSearch() {
        String text = UiUtils.text(etSearch);
        if (text.length() < MIN_CHARS) {
            subjectAdapter.setItems(null);
            taskAdapter.setItems(null);
            tvSubjectsHeader.setVisibility(View.GONE);
            tvTasksHeader.setVisibility(View.GONE);
            tvEmpty.setText(R.string.search_start);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        List<Subject> subjects = subjectDAO.search(userId, text);
        List<Task> tasks = taskDAO.search(userId, text);

        subjectAdapter.setItems(subjects);
        taskAdapter.setItems(tasks);

        tvSubjectsHeader.setText(getString(R.string.search_subjects_header, subjects.size()));
        tvTasksHeader.setText(getString(R.string.search_tasks_header, tasks.size()));
        tvSubjectsHeader.setVisibility(subjects.isEmpty() ? View.GONE : View.VISIBLE);
        tvTasksHeader.setVisibility(tasks.isEmpty() ? View.GONE : View.VISIBLE);

        boolean nothing = subjects.isEmpty() && tasks.isEmpty();
        tvEmpty.setText(getString(R.string.search_no_result, text));
        tvEmpty.setVisibility(nothing ? View.VISIBLE : View.GONE);
    }
}
