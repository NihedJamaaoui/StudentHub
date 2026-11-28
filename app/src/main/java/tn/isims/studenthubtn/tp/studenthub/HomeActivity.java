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
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.UserDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

public class HomeActivity extends AppCompatActivity {

    private static final int RECENT_MAX = 3; // nombre de matieres affichees sur l'accueil

    private SessionManager session;
    private SubjectDAO subjectDAO;
    private SubjectAdapter recentAdapter;
    private TextView tvSubjectsCount, tvSubjectsSummary;
    private View cardHomeEmpty, btnSeeAll;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        userId = session.getUserId();
        User user = new UserDAO(this).findById(userId);
        if (user == null) {          // pas connecte -> retour a la connexion
            logout();
            return;
        }

        setContentView(R.layout.activity_home);
        subjectDAO = new SubjectDAO(this);

        // ----- En-tete : avatar, salutation, date -----
        TextView tvAvatar = findViewById(R.id.tvAvatar);
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        TextView tvDate = findViewById(R.id.tvDate);

        tvAvatar.setText(UiUtils.initials(user.getPrenom() + " " + user.getNom()));
        tvGreeting.setText(getString(R.string.greeting, user.getPrenom()));

        Locale locale = UiUtils.currentLocale(this);
        String date = new SimpleDateFormat("EEEE d MMMM", locale).format(new Date());
        tvDate.setText(date.substring(0, 1).toUpperCase(locale) + date.substring(1));

        findViewById(R.id.btnLangue).setOnClickListener(v -> UiUtils.toggleLanguage(this));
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
        findViewById(R.id.cardTasks).setOnClickListener(this::showComingSoon);
        findViewById(R.id.cardDeadlines).setOnClickListener(this::showComingSoon);
        findViewById(R.id.cardProfile).setOnClickListener(this::showComingSoon);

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
    }

    private void openSubjects() {
        startActivity(new Intent(this, SubjectsActivity.class));
    }

    private void openAddSubject() {
        startActivity(new Intent(this, AddSubjectActivity.class));
    }

    private void showComingSoon(View anchor) {
        Snackbar.make(anchor, R.string.coming_soon, Snackbar.LENGTH_SHORT).show();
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
