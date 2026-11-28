package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;

public class SubjectDetailsActivity extends AppCompatActivity {

    private SubjectDAO dao;
    private Subject subject;
    private int subjectId;
    private TextView tvName, tvCode, tvTeacher, tvDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subject_details);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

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
    }

    // Recharge les infos a chaque affichage (par exemple apres une modification)
    @Override
    protected void onResume() {
        super.onResume();
        subject = dao.findById(subjectId);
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
    }

    private void confirmDelete() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_subject_title)
                .setMessage(getString(R.string.delete_subject_message_named, subject.getName()))
                .setIcon(R.drawable.ic_delete)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_button, (d, w) -> {
                    if (dao.delete(subjectId) > 0) {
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
