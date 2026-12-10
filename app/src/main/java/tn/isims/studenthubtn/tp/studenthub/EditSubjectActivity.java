package tn.isims.studenthubtn.tp.studenthub;

import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.SubjectForm;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

public class EditSubjectActivity extends AppCompatActivity {

    private SubjectForm form;
    private SubjectDAO dao;
    private Subject subject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_subject);

        dao = new SubjectDAO(this);
        subject = dao.findById(getIntent().getIntExtra("subject_id", -1),
                new SessionManager(this).getUserId());
        if (subject == null) { finish(); return; }

        // Le formulaire est pre-rempli avec les informations actuelles
        form = new SubjectForm(this);
        form.fill(subject);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_subjects);

        MaterialButton btnSave = findViewById(R.id.btnEdit);
        btnSave.setOnClickListener(v -> save());

        // Retour : si quelque chose a ete modifie, on demande confirmation
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (form.hasChanges()) confirmDiscard();
                else finish();
            }
        });
    }

    private void save() {
        // Rien n'a change : on ferme simplement l'ecran
        if (!form.hasChanges()) { finish(); return; }

        if (!form.validate(dao, subject.getUserId(), subject.getId())) return;

        subject.setName(form.name());
        subject.setCode(form.code());
        subject.setTeacher(form.teacher());
        subject.setDescription(form.description());

        if (dao.update(subject) > 0) {
            UiUtils.hideKeyboard(this);
            Toast.makeText(this, R.string.subject_updated_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.subject_updated_error, Toast.LENGTH_SHORT).show();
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
