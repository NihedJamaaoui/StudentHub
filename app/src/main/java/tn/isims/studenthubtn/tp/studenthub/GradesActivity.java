package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Map;

import tn.isims.studenthubtn.tp.studenthub.dao.GradeDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Grade;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeCalculator;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeUi;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;

/**
 * TP 8 (v2.1) — « Mes notes » : la moyenne générale et la moyenne de chaque matière,
 * avec la mention et une barre de progression colorée.
 */
public class GradesActivity extends AppCompatActivity {

    private int userId;
    private GradeDAO gradeDAO;
    private SubjectDAO subjectDAO;
    private TextView tvGeneralAverage, tvGeneralMention, tvGeneralCount, tvEmpty;
    private LinearLayout layoutSubjects;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_grades);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_home);

        userId = new SessionManager(this).getUserId();
        gradeDAO = new GradeDAO(this);
        subjectDAO = new SubjectDAO(this);

        tvGeneralAverage = findViewById(R.id.tvGeneralAverage);
        tvGeneralMention = findViewById(R.id.tvGeneralMention);
        tvGeneralCount = findViewById(R.id.tvGeneralCount);
        tvEmpty = findViewById(R.id.tvGradesEmpty);
        layoutSubjects = findViewById(R.id.layoutSubjectAverages);
    }

    // Recalcule à chaque retour (par exemple après l'ajout d'une note dans une matière)
    @Override
    protected void onResume() {
        super.onResume();
        List<Grade> grades = gradeDAO.findByUser(userId);
        List<Subject> subjects = subjectDAO.findByUser(userId);
        Map<Integer, List<Grade>> bySubject = GradeCalculator.groupBySubject(grades);

        // ----- Moyenne générale -----
        double general = GradeCalculator.generalAverage(grades);
        boolean none = Double.isNaN(general);
        tvGeneralAverage.setText(none ? "—" : GradeUi.format(this, general));
        tvGeneralMention.setVisibility(none ? View.GONE : View.VISIBLE);
        tvGeneralMention.setText(GradeUi.mentionLabel(this, GradeCalculator.mention(general)));
        tvGeneralCount.setText(getResources().getQuantityString(R.plurals.grades_count_plural,
                grades.size(), grades.size()));
        // Lecteur d'écran : la carte est lue en une seule phrase claire
        findViewById(R.id.cardGeneralAverage).setContentDescription(
                getString(R.string.grades_general_average) + " : " + GradeUi.summary(this, general));

        // ----- Une carte par matière -----
        layoutSubjects.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Subject s : subjects) {
            List<Grade> list = bySubject.get(s.getId());
            double avg = GradeCalculator.weightedAverage(list);
            int count = list == null ? 0 : list.size();

            View row = inflater.inflate(R.layout.item_subject_average, layoutSubjects, false);
            ((TextView) row.findViewById(R.id.tvAvgSubjectName)).setText(s.getName());
            ((TextView) row.findViewById(R.id.tvAvgSubjectMeta)).setText(count == 0
                    ? getString(R.string.grades_none)
                    : getResources().getQuantityString(R.plurals.grades_count_plural, count, count)
                    + " · " + GradeUi.mentionLabel(this, GradeCalculator.mention(avg)));

            TextView tvValue = row.findViewById(R.id.tvAvgSubjectValue);
            tvValue.setText(count == 0 ? "—" : GradeUi.format(this, avg));
            tvValue.setTextColor(GradeUi.mentionColor(this, avg));

            LinearProgressIndicator bar = row.findViewById(R.id.progressAvgSubject);
            bar.setProgress(GradeCalculator.toPercent(avg));
            bar.setIndicatorColor(GradeUi.mentionColor(this, avg));

            row.setContentDescription(s.getName() + " : " + GradeUi.summary(this, avg));
            row.setOnClickListener(v -> {
                Intent i = new Intent(this, SubjectDetailsActivity.class);
                i.putExtra("subject_id", s.getId());
                startActivity(i);
            });
            layoutSubjects.addView(row);
        }
        tvEmpty.setVisibility(subjects.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
