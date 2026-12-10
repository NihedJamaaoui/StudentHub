package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.adapter.SubjectAdapter;
import tn.isims.studenthubtn.tp.studenthub.adapter.TaskAdapter;
import tn.isims.studenthubtn.tp.studenthub.dao.GradeDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.UserDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeCalculator;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeUi;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskStatusMenu;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

public class HomeActivity extends AppCompatActivity {

    private static final int RECENT_MAX = 3; // nombre de matieres affichees sur l'accueil

    private SessionManager session;
    private SubjectDAO subjectDAO;
    private SubjectAdapter recentAdapter;
    private TextView tvSubjectsCount, tvSubjectsSummary, tvTasksSummary, tvDeadlinesSummary;
    private View cardHomeEmpty, btnSeeAll, layoutUpcoming;
    private TaskDAO taskDAO;
    private TaskAdapter upcomingAdapter;
    private int userId;
    private GradeDAO gradeDAO;
    private TextView tvGradesSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        userId = session.getUserId();
        // Session expirée (30 jours sans activité) ou compte supprimé -> retour à la connexion
        User user = session.isLoggedIn() ? new UserDAO(this).findById(userId) : null;
        if (user == null) {
            logout();
            return;
        }

        setContentView(R.layout.activity_home);
        subjectDAO = new SubjectDAO(this);
        taskDAO = new TaskDAO(this);

        // ----- En-tete : avatar, salutation, date -----
        TextView tvAvatar = findViewById(R.id.tvAvatar);
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        TextView tvDate = findViewById(R.id.tvDate);

        tvAvatar.setText(UiUtils.initials(user.getPrenom() + " " + user.getNom()));
        tvGreeting.setText(getString(R.string.greeting, user.getPrenom()));

        Locale locale = UiUtils.currentLocale(this);
        String date = new SimpleDateFormat("EEEE d MMMM", locale).format(new Date());
        tvDate.setText(date.substring(0, 1).toUpperCase(locale) + date.substring(1));

        findViewById(R.id.btnSearch).setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));
        findViewById(R.id.btnLangue).setOnClickListener(v -> UiUtils.showLanguageDialog(this));
        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());

        // ----- Tableau de bord -----
        tvSubjectsCount = findViewById(R.id.tvSubjectsCount);
        tvSubjectsSummary = findViewById(R.id.tvSubjectsSummary);
        cardHomeEmpty = findViewById(R.id.cardHomeEmpty);
        btnSeeAll = findViewById(R.id.btnSeeAll);

        findViewById(R.id.btnHeaderAdd).setOnClickListener(v -> openAddSubject());
        findViewById(R.id.btnAddFirstSubject).setOnClickListener(v -> openAddSubject());

        // ----- Acces rapide -----
        findViewById(R.id.cardSubjects).setOnClickListener(v -> openSubjects());
        btnSeeAll.setOnClickListener(v -> openSubjects());
        findViewById(R.id.cardTasks).setOnClickListener(v -> openTasks(null));
        findViewById(R.id.cardDeadlines).setOnClickListener(v -> openTasks(null));
        findViewById(R.id.btnSeeAllTasks).setOnClickListener(v -> openTasks(null));
        tvTasksSummary = findViewById(R.id.tvTasksSummary);
        tvDeadlinesSummary = findViewById(R.id.tvDeadlinesSummary);
        layoutUpcoming = findViewById(R.id.layoutUpcoming);

        // ----- Ma moyenne (TP 8, v2.1) -----
        gradeDAO = new GradeDAO(this);
        tvGradesSummary = findViewById(R.id.tvGradesSummary);
        findViewById(R.id.cardGrades).setOnClickListener(v ->
                startActivity(new Intent(this, GradesActivity.class)));

        // ----- Prochaines echeances (3 taches non terminees les plus proches) -----
        RecyclerView rvTasks = findViewById(R.id.rvUpcomingTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        upcomingAdapter = new TaskAdapter(new TaskAdapter.Listener() {
            @Override public void onClick(Task t) {
                Intent i = new Intent(HomeActivity.this, TaskDetailsActivity.class);
                i.putExtra("task_id", t.getId());
                startActivity(i);
            }
            @Override public void onStatusClick(Task t, View anchor) {
                TaskStatusMenu.show(HomeActivity.this, anchor, t, status -> {
                    taskDAO.updateStatus(t.getId(), userId, status);
                    Snackbar.make(rvTasks, getString(R.string.task_status_changed,
                            TaskUi.statusLabel(HomeActivity.this, status)), Snackbar.LENGTH_SHORT)
                            .setAnchorView(R.id.bottomNav).show();
                    refreshTasks();
                });
            }
        });
        rvTasks.setAdapter(upcomingAdapter);

        // ----- Barre de navigation du bas -----
        BottomNav.setup(this, R.id.nav_home);

        // ----- Apercu des matieres -----
        RecyclerView rv = findViewById(R.id.rvRecentSubjects);
        rv.setLayoutManager(new LinearLayoutManager(this));
        recentAdapter = new SubjectAdapter(null, subject -> {
            Intent i = new Intent(this, SubjectDetailsActivity.class);
            i.putExtra("subject_id", subject.getId());
            startActivity(i);
        });
        rv.setAdapter(recentAdapter);
    }

    // Appele a chaque retour sur l'accueil -> les chiffres sont toujours a jour
    @Override
    protected void onResume() {
        super.onResume();
        if (session != null) session.touch();
        if (subjectDAO == null) return;

        List<Subject> subjects = subjectDAO.findByUser(userId);
        int count = subjects.size();

        tvSubjectsCount.setText(String.valueOf(count));
        tvSubjectsSummary.setText(count == 0
                ? getString(R.string.subjects_placeholder)
                : getResources().getQuantityString(R.plurals.subjects_count_plural, count, count));

        recentAdapter.setItems(subjects.subList(0, Math.min(RECENT_MAX, count)));
        cardHomeEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        btnSeeAll.setVisibility(count == 0 ? View.GONE : View.VISIBLE);

        refreshTasks();

        double average = GradeCalculator.generalAverage(gradeDAO.findByUser(userId));
        tvGradesSummary.setText(GradeUi.summary(this, average));
    }

    /** Résumé des tâches sur l'accueil : à faire, en retard et prochaine échéance. */
    private void refreshTasks() {
        String today = TaskUi.todayIso();
        int[] c = taskDAO.countByStatus(userId);
        int active = c[0] + c[1];
        int overdue = taskDAO.countOverdue(userId, today);

        if (c[0] + c[1] + c[2] == 0) tvTasksSummary.setText(R.string.tasks_placeholder);
        else if (overdue > 0) tvTasksSummary.setText(
                getResources().getQuantityString(R.plurals.tasks_overdue_summary, overdue, overdue));
        else tvTasksSummary.setText(
                getResources().getQuantityString(R.plurals.tasks_active_summary, active, active));

        List<Task> upcoming = taskDAO.findUpcoming(userId, today, 3);
        tvDeadlinesSummary.setText(upcoming.isEmpty() ? getString(R.string.deadlines_placeholder)
                : TaskUi.relative(this, upcoming.get(0).getDueDate()) + " · " + upcoming.get(0).getTitle());
        upcomingAdapter.setItems(upcoming);
        layoutUpcoming.setVisibility(upcoming.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openTasks(String filter) {
        Intent i = new Intent(this, TasksActivity.class);
        if (filter != null) i.putExtra("filter", filter);
        startActivity(i);
    }

    private void openSubjects() {
        startActivity(new Intent(this, SubjectsActivity.class));
    }

    private void openAddSubject() {
        startActivity(new Intent(this, AddSubjectActivity.class));
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> logout())
                .show();
    }

    private void logout() {
        session.logout();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
