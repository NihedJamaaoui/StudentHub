package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.adapter.TaskAdapter;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/**
 * Liste des tâches de l'utilisateur connecté (Exercice 5) avec :
 * changement de statut depuis la liste (Ex. 7), suppression confirmée (Ex. 8),
 * filtres par statut et par matière, tri, tâches en retard et compteurs (Bonus 1 à 5).
 *
 * Extras facultatifs : « filter » (ALL, ACTIVE, TODO, IN_PROGRESS, DONE, OVERDUE)
 * et « subject_id » (afficher seulement les tâches d'une matière).
 */
public class TasksActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private static final String F_ALL = "ALL", F_ACTIVE = "ACTIVE", F_OVERDUE = "OVERDUE";

    private TaskDAO dao;
    private TaskAdapter adapter;
    private int userId;

    private final List<Task> allTasks = new ArrayList<>();
    private String statusFilter = F_ALL;
    private int subjectFilter = -1;           // -1 = toutes les matières
    private String subjectFilterName = null;
    private TaskDAO.Sort sort = TaskDAO.Sort.DUE_DATE;
    private String query = "";

    private MaterialToolbar toolbar;
    private RecyclerView recycler;
    private View layoutEmpty, coordinator;
    private TextView tvEmpty, tvEmptyMessage, tvCountTodo, tvCountProgress, tvCountDone, tvCountOverdue;
    private ImageView ivEmpty;
    private com.google.android.material.button.MaterialButton btnEmptyAction;
    private ChipGroup chipGroupStatus;
    private Chip chipSubject;
    private ExtendedFloatingActionButton fab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = new SessionManager(this).getUserId();
        if (userId == -1) { finish(); return; }
        setContentView(R.layout.activity_tasks);

        dao = new TaskDAO(this);
        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        coordinator = findViewById(R.id.coordinator);
        recycler = findViewById(R.id.recyclerTasks);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
        ivEmpty = findViewById(R.id.ivEmpty);
        btnEmptyAction = findViewById(R.id.btnEmptyAction);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        chipSubject = findViewById(R.id.chipSubjectFilter);
        fab = findViewById(R.id.fabAddTask);
        tvCountTodo = findViewById(R.id.tvCountTodo);
        tvCountProgress = findViewById(R.id.tvCountProgress);
        tvCountDone = findViewById(R.id.tvCountDone);
        tvCountOverdue = findViewById(R.id.tvCountOverdue);

        adapter = new TaskAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        attachSwipeToDelete();

        fab.setOnClickListener(v -> openAddTask());
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 6) fab.shrink();
                else if (dy < -6) fab.extend();
            }
        });

        // ----- Filtres reçus (depuis l'accueil ou le détail d'une matière) -----
        String f = getIntent().getStringExtra("filter");
        if (f != null) statusFilter = f;
        subjectFilter = getIntent().getIntExtra("subject_id", -1);
        if (subjectFilter != -1) {
            Subject s = new SubjectDAO(this).findById(subjectFilter);
            if (s != null) subjectFilterName = s.getName(); else subjectFilter = -1;
        }
        checkChipFor(statusFilter);

        chipGroupStatus.setOnCheckedStateChangeListener((group, ids) -> {
            statusFilter = filterForChip(group.getCheckedChipId());
            applyFilters();
        });
        chipSubject.setOnClickListener(v -> showSubjectFilter());
        chipSubject.setOnCloseIconClickListener(v -> showSubjectFilter());

        // Les compteurs servent aussi de raccourcis de filtre
        findViewById(R.id.statTodo).setOnClickListener(v -> checkChipFor(Task.STATUS_TODO));
        findViewById(R.id.statProgress).setOnClickListener(v -> checkChipFor(Task.STATUS_IN_PROGRESS));
        findViewById(R.id.statDone).setOnClickListener(v -> checkChipFor(Task.STATUS_DONE));
        findViewById(R.id.statOverdue).setOnClickListener(v -> checkChipFor(F_OVERDUE));

        setupMenu();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    // =========================== Chargement ===========================

    private void loadTasks() {
        allTasks.clear();
        allTasks.addAll(dao.findByUser(userId, sort));
        updateCounters();
        applyFilters();
    }

    private void updateCounters() {
        int[] c = dao.countByStatus(userId);
        tvCountTodo.setText(String.valueOf(c[0]));
        tvCountProgress.setText(String.valueOf(c[1]));
        tvCountDone.setText(String.valueOf(c[2]));
        tvCountOverdue.setText(String.valueOf(dao.countOverdue(userId, TaskUi.todayIso())));

        int total = c[0] + c[1] + c[2];
        toolbar.setSubtitle(total == 0 ? null
                : getResources().getQuantityString(R.plurals.tasks_count_plural, total, total));
    }

    /** Applique le statut, la matière et la recherche sur la liste complète. */
    private void applyFilters() {
        List<Task> shown = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT);
        for (Task t : allTasks) {
            if (subjectFilter != -1 && t.getSubjectId() != subjectFilter) continue;
            if (!matchesStatus(t)) continue;
            if (!q.isEmpty() && !contains(t.getTitle(), q) && !contains(t.getDescription(), q)
                    && !contains(t.getSubjectName(), q)) continue;
            shown.add(t);
        }
        adapter.setItems(shown);

        chipSubject.setText(subjectFilter == -1 ? getString(R.string.filter_all_subjects) : subjectFilterName);
        updateEmptyState();
    }

    private boolean matchesStatus(Task t) {
        switch (statusFilter) {
            case F_ACTIVE: return !t.isDone();
            case F_OVERDUE: return TaskUi.isOverdue(t);
            case Task.STATUS_TODO:
            case Task.STATUS_IN_PROGRESS:
            case Task.STATUS_DONE: return statusFilter.equals(t.getStatus());
            default: return true;
        }
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private void updateEmptyState() {
        boolean hasResults = adapter.getItemCount() > 0;
        recycler.setVisibility(hasResults ? View.VISIBLE : View.INVISIBLE);
        layoutEmpty.setVisibility(hasResults ? View.GONE : View.VISIBLE);
        if (hasResults) { fab.show(); return; }

        if (allTasks.isEmpty()) {
            // Aucune tâche : on invite à créer la première
            ivEmpty.setImageResource(R.drawable.ic_task);
            tvEmpty.setText(R.string.no_tasks_yet);
            tvEmptyMessage.setText(R.string.empty_tasks_message);
            btnEmptyAction.setText(R.string.add_first_task);
            btnEmptyAction.setIconResource(R.drawable.ic_add);
            btnEmptyAction.setOnClickListener(v -> openAddTask());
            fab.hide();
        } else {
            // Le filtre ou la recherche ne trouvent rien
            ivEmpty.setImageResource(R.drawable.ic_filter);
            tvEmpty.setText(R.string.no_results_title);
            tvEmptyMessage.setText(query.isEmpty() ? getString(R.string.no_tasks_for_filter)
                    : getString(R.string.no_tasks_for_query, query));
            btnEmptyAction.setText(R.string.clear_filters);
            btnEmptyAction.setIconResource(R.drawable.ic_close);
            btnEmptyAction.setOnClickListener(v -> clearFilters());
            fab.show();
        }
    }

    private void clearFilters() {
        subjectFilter = -1;
        subjectFilterName = null;
        checkChipFor(F_ALL);
        applyFilters();
    }

    // =========================== Filtres et tri ===========================

    private void checkChipFor(String filter) {
        int id = R.id.chipAll;
        if (F_ACTIVE.equals(filter)) id = R.id.chipActive;
        else if (Task.STATUS_TODO.equals(filter)) id = R.id.chipTodo;
        else if (Task.STATUS_IN_PROGRESS.equals(filter)) id = R.id.chipProgress;
        else if (Task.STATUS_DONE.equals(filter)) id = R.id.chipDone;
        else if (F_OVERDUE.equals(filter)) id = R.id.chipOverdue;
        chipGroupStatus.check(id);
        statusFilter = filterForChip(id);
    }

    private String filterForChip(int id) {
        if (id == R.id.chipActive) return F_ACTIVE;
        if (id == R.id.chipTodo) return Task.STATUS_TODO;
        if (id == R.id.chipProgress) return Task.STATUS_IN_PROGRESS;
        if (id == R.id.chipDone) return Task.STATUS_DONE;
        if (id == R.id.chipOverdue) return F_OVERDUE;
        return F_ALL;
    }

    private void showSubjectFilter() {
        List<Subject> subjects = new SubjectDAO(this).findByUser(userId);
        PopupMenu menu = new PopupMenu(this, chipSubject);
        menu.getMenu().add(Menu.NONE, -1, 0, R.string.filter_all_subjects);
        for (int i = 0; i < subjects.size(); i++) {
            menu.getMenu().add(Menu.NONE, subjects.get(i).getId(), i + 1, subjects.get(i).getName());
        }
        menu.setOnMenuItemClickListener(item -> {
            subjectFilter = item.getItemId();
            subjectFilterName = subjectFilter == -1 ? null : item.getTitle().toString();
            applyFilters();
            return true;
        });
        menu.show();
    }

    private void setupMenu() {
        MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_search_tasks);
        SearchView searchView = (SearchView) searchItem.getActionView();
        if (searchView != null) {
            searchView.setQueryHint(getString(R.string.search_tasks));
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override public boolean onQueryTextSubmit(String text) {
                    searchView.clearFocus();
                    return true;
                }
                @Override public boolean onQueryTextChange(String text) {
                    query = text == null ? "" : text.trim();
                    applyFilters();
                    return true;
                }
            });
        }
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.sort_due_date) sort = TaskDAO.Sort.DUE_DATE;
            else if (id == R.id.sort_priority) sort = TaskDAO.Sort.PRIORITY;
            else if (id == R.id.sort_recent) sort = TaskDAO.Sort.RECENT;
            else return false;
            item.setChecked(true);
            loadTasks();
            return true;
        });
    }

    // =========================== Actions sur une tâche ===========================

    @Override
    public void onClick(Task t) {
        Intent i = new Intent(this, TaskDetailsActivity.class);
        i.putExtra("task_id", t.getId());
        startActivity(i);
    }

    @Override
    public void onToggleDone(Task t) {
        changeStatus(t, t.isDone() ? Task.STATUS_TODO : Task.STATUS_DONE);
    }

    @Override
    public void onStatusClick(Task t, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.menu_task_status);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            String status = id == R.id.status_done ? Task.STATUS_DONE
                    : id == R.id.status_in_progress ? Task.STATUS_IN_PROGRESS : Task.STATUS_TODO;
            if (!status.equals(t.getStatus())) changeStatus(t, status);
            return true;
        });
        menu.show();
    }

    /** Ex. 7 : mise à jour dans SQLite, actualisation, message de confirmation (avec « Annuler »). */
    private void changeStatus(Task t, String newStatus) {
        String oldStatus = t.getStatus();
        if (dao.updateStatus(t.getId(), userId, newStatus) == 0) {
            Toast.makeText(this, R.string.task_status_error, Toast.LENGTH_SHORT).show();
            return;
        }
        loadTasks();
        Snackbar.make(coordinator, getString(R.string.task_status_changed,
                        TaskUi.statusLabel(this, newStatus)), Snackbar.LENGTH_LONG)
                .setAnchorView(fab.isShown() ? fab : null)
                .setAction(R.string.undo, v -> {
                    dao.updateStatus(t.getId(), userId, oldStatus);
                    loadTasks();
                })
                .show();
    }

    /** Ex. 8 : boîte de dialogue « Annuler / Supprimer » avant toute suppression. */
    private void confirmDelete(Task t, Runnable onCancel) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_task_title)
                .setMessage(getString(R.string.delete_task_message, t.getTitle()))
                .setIcon(R.drawable.ic_delete)
                .setNegativeButton(R.string.cancel, (d, w) -> { if (onCancel != null) onCancel.run(); })
                .setOnCancelListener(d -> { if (onCancel != null) onCancel.run(); })
                .setPositiveButton(R.string.delete_button, (d, w) -> deleteTask(t))
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.sh_error));
    }

    private void deleteTask(Task t) {
        if (dao.delete(t.getId(), userId) == 0) {
            Toast.makeText(this, R.string.task_deleted_error, Toast.LENGTH_SHORT).show();
            loadTasks();
            return;
        }
        loadTasks();
        Snackbar.make(coordinator, R.string.task_deleted_success, Snackbar.LENGTH_LONG)
                .setAnchorView(fab.isShown() ? fab : null)
                .setAction(R.string.undo, v -> { dao.restore(t); loadTasks(); })
                .show();
    }

    /** Glisser une tâche vers la gauche pour la supprimer (avec confirmation). */
    private void attachSwipeToDelete() {
        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_delete);
        ColorDrawable background = new ColorDrawable(ContextCompat.getColor(this, R.color.sh_error));
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                            @NonNull RecyclerView.ViewHolder target) { return false; }

            @Override public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                Task t = adapter.getItem(pos);
                confirmDelete(t, () -> adapter.notifyItemChanged(pos));
            }

            @Override public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                              @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                              int actionState, boolean active) {
                View item = vh.itemView;
                if (dX < 0 && icon != null) {
                    background.setBounds(item.getRight() + (int) dX, item.getTop() + 12,
                            item.getRight(), item.getBottom() - 12);
                    background.draw(c);
                    int size = icon.getIntrinsicHeight();
                    int top = item.getTop() + (item.getHeight() - size) / 2;
                    int right = item.getRight() - 48;
                    icon.setBounds(right - size, top, right, top + size);
                    icon.setTint(ContextCompat.getColor(TasksActivity.this, R.color.sh_on_error));
                    icon.draw(c);
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, active);
            }
        }).attachToRecyclerView(recycler);
    }

    private void openAddTask() {
        Intent i = new Intent(this, AddTaskActivity.class);
        if (subjectFilter != -1) i.putExtra("subject_id", subjectFilter);
        startActivity(i);
    }
}
