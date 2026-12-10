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

public class AddSubjectActivity extends AppCompatActivity {

    private SubjectForm form;
    private SubjectDAO dao;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_subject);

        dao = new SubjectDAO(this);
        userId = new SessionManager(this).getUserId();
        form = new SubjectForm(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // Barre du bas : l'onglet parent est en évidence et ramène à sa liste
        BottomNav.setupChild(this, R.id.nav_subjects);

        MaterialButton btnAdd = findViewById(R.id.btnAdd);
        btnAdd.setOnClickListener(v -> addSubject());

        // Retour : si l'utilisateur a commence a remplir, on lui demande confirmation
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (form.hasChanges()) confirmDiscard();
                else finish();
            }
        });
    }

    private void addSubject() {
        if (!form.validate(dao, userId, -1)) return;

        Subject s = new Subject(form.name(), form.code(), form.teacher(), form.description(), userId);
        long id = dao.insert(s);
        if (id > 0) {
            UiUtils.hideKeyboard(this);
            Toast.makeText(this, R.string.subject_added_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.subject_added_error, Toast.LENGTH_SHORT).show();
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
