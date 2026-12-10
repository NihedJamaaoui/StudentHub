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
import com.google.android.material.card.MaterialCardView;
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
import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskStatusMenu;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/**
 * Liste des tâches de l'utilisateur connecté (Exercice 5) avec :
 * changement de statut par la liste déroulante (Ex. 7), suppression confirmée (Ex. 8),
 * tri, tâches en retard, et 4 cadres-compteurs qui servent aussi de filtres (Bonus 1 à 5).
 * Le cadre choisi devient plus foncé ; le toucher à nouveau affiche toutes les tâches.
 *
 * Extras facultatifs : « filter » (TODO, IN_PROGRESS, DONE, OVERDUE)
 * et « subject_id » (afficher seulement les tâches d'une matière).
 */
public class TasksActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private static final String F_ALL = "ALL", F_OVERDUE = "OVERDUE";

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
    // Les 4 cadres-filtres : statut, cadre, chiffre, libellé, couleur claire, couleur foncée
    private final String[] cardFilters = {Task.STATUS_TODO, Task.STATUS_IN_PROGRESS, Task.STATUS_DONE, F_OVERDUE};
    private MaterialCardView[] cards;
    private TextView[] cardCounts, cardLabels;
    private static final int[][] CARD_COLORS = {
            {R.color.sh_status_todo_bg, R.color.sh_status_todo},
            {R.color.sh_status_progress_bg, R.color.sh_status_progress},
            {R.color.sh_status_done_bg, R.color.sh_status_done},
            {R.color.sh_priority_high_bg, R.color.sh_priority_high}};
    private ImageView ivEmpty;
    private com.google.android.material.button.MaterialButton btnEmptyAction;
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
        fab = findViewById(R.id.fabAddTask);
        tvCountTodo = findViewById(R.id.tvCountTodo);
        tvCountProgress = findViewById(R.id.tvCountProgress);
        tvCountDone = findViewById(R.id.tvCountDone);
        tvCountOverdue = findViewById(R.id.tvCountOverdue);
        cards = new MaterialCardView[]{findViewById(R.id.statTodo), findViewById(R.id.statProgress),
                findViewById(R.id.statDone), findViewById(R.id.statOverdue)};
        cardCounts = new TextView[]{tvCountTodo, tvCountProgress, tvCountDone, tvCountOverdue};
        cardLabels = new TextView[]{findViewById(R.id.tvLabelTodo), findViewById(R.id.tvLabelProgress),
                findViewById(R.id.tvLabelDone), findViewById(R.id.tvLabelOverdue)};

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
        if (!F_OVERDUE.equals(statusFilter) && !Task.STATUS_TODO.equals(statusFilter)
                && !Task.STATUS_IN_PROGRESS.equals(statusFilter) && !Task.STATUS_DONE.equals(statusFilter)) {
            statusFilter = F_ALL;
        }
        subjectFilter = getIntent().getIntExtra("subject_id", -1);
        if (subjectFilter != -1) {
            Subject s = new SubjectDAO(this).findById(subjectFilter, userId);
            if (s != null) subjectFilterName = s.getName(); else subjectFilter = -1;
        }
        // Les cadres-compteurs servent de filtres : appuyer = filtrer, appuyer à nouveau = tout afficher
        for (int i = 0; i < cards.length; i++) {
            String filter = cardFilters[i];
            cards[i].setOnClickListener(v -> {
                statusFilter = filter.equals(statusFilter) ? F_ALL : filter;
                applyFilters();
            });
        }

        setupMenu();
        BottomNav.setup(this, R.id.nav_tasks);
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

    }

    /** Le cadre du filtre choisi devient foncé (texte clair) ; les autres restent clairs. */
    private void highlightSelectedCard() {
        for (int i = 0; i < cards.length; i++) {
            boolean selected = cardFilters[i].equals(statusFilter);
            int light = ContextCompat.getColor(this, CARD_COLORS[i][0]);
            int dark = ContextCompat.getColor(this, CARD_COLORS[i][1]);
            int onDark = ContextCompat.getColor(this, R.color.sh_surface);
            cards[i].setCardBackgroundColor(selected ? dark : light);
            cardCounts[i].setTextColor(selected ? onDark : dark);
            cardLabels[i].setTextColor(selected ? onDark : dark);
            cards[i].setSelected(selected);
            cards[i].setContentDescription(cardLabels[i].getText() + " : " + cardCounts[i].getText()
                    + (selected ? ", " + getString(R.string.filter_selected) : ""));
        }
    }

    /** Sous-titre : nombre de tâches affichées et matière filtrée. */
    private void updateSubtitle(int shown) {
        String count = getResources().getQuantityString(R.plurals.tasks_count_plural, shown, shown);
        toolbar.setSubtitle(subjectFilter == -1 ? count : subjectFilterName + " · " + count);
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

        highlightSelectedCard();
        updateSubtitle(shown.size());
        updateEmptyState();
    }

    private boolean matchesStatus(Task t) {
        switch (statusFilter) {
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
        statusFilter = F_ALL;
        applyFilters();
    }

    // =========================== Filtres et tri ===========================

    private void showSubjectFilter() {
        List<Subject> subjects = new SubjectDAO(this).findByUser(userId);
        View anchor = toolbar.findViewById(R.id.action_filter_subject);
        PopupMenu menu = new PopupMenu(this, anchor != null ? anchor : toolbar);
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
            if (id == R.id.action_filter_subject) { showSubjectFilter(); return true; }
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

    /** Ex. 7 : la pastille de statut est une liste déroulante (À faire / En cours / Terminée). */
    @Override
    public void onStatusClick(Task t, View anchor) {
        TaskStatusMenu.show(this, anchor, t, status -> changeStatus(t, status));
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
