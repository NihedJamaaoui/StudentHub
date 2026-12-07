package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.UserDAO;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

/**
 * Mon profil : gestion du compte et de l'accès de chaque utilisateur.
 * - modifier son nom ;
 * - changer son mot de passe (l'ancien est demandé) ;
 * - se déconnecter ;
 * - supprimer son compte (mot de passe demandé ; matières et tâches supprimées avec lui).
 */
public class ProfileActivity extends AppCompatActivity {

    private UserDAO userDAO;
    private SessionManager session;
    private int userId;
    private User user;

    private TextView tvAvatar, tvName, tvEmail, tvStatSubjects, tvStatTasks, tvStatDone, tvCompletion;
    private LinearProgressIndicator progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        userDAO = new UserDAO(this);
        userId = session.getUserId();
        if (userDAO.findById(userId) == null) { goToLogin(); return; }

        setContentView(R.layout.activity_profile);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvAvatar = findViewById(R.id.tvProfileAvatar);
        tvName = findViewById(R.id.tvProfileName);
        tvEmail = findViewById(R.id.tvProfileEmail);
        tvStatSubjects = findViewById(R.id.tvStatSubjects);
        tvStatTasks = findViewById(R.id.tvStatTasks);
        tvStatDone = findViewById(R.id.tvStatDone);
        tvCompletion = findViewById(R.id.tvCompletion);
        progress = findViewById(R.id.progressCompletion);

        findViewById(R.id.rowEditName).setOnClickListener(v -> showEditName());
        findViewById(R.id.rowChangePassword).setOnClickListener(v -> showChangePassword());
        findViewById(R.id.rowLanguage).setOnClickListener(v -> UiUtils.showLanguageDialog(this));
        findViewById(R.id.rowLogout).setOnClickListener(v -> confirmLogout());
        findViewById(R.id.rowDeleteAccount).setOnClickListener(v -> showDeleteAccount());

        // Barre de navigation du bas
        BottomNav.setup(this, R.id.nav_profile);
    }

    @Override
    protected void onResume() {
        super.onResume();
        user = userDAO.findById(userId);
        if (user == null) { goToLogin(); return; }
        refresh();
    }

    private void refresh() {
        String fullName = user.getPrenom() + " " + user.getNom();
        tvAvatar.setText(UiUtils.initials(fullName));
        tvName.setText(fullName);
        tvEmail.setText(user.getEmail());

        int subjects = new SubjectDAO(this).findByUser(userId).size();
        int[] c = new TaskDAO(this).countByStatus(userId);
        int total = c[0] + c[1] + c[2];
        int percent = total == 0 ? 0 : Math.round(c[2] * 100f / total);

        tvStatSubjects.setText(String.valueOf(subjects));
        tvStatTasks.setText(String.valueOf(total));
        tvStatDone.setText(String.valueOf(c[2]));
        progress.setProgressCompat(percent, true);
        tvCompletion.setText(total == 0 ? getString(R.string.profile_no_tasks)
                : getString(R.string.profile_completion, percent));
    }

    // ===================== Modifier le nom =====================

    private void showEditName() {
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_name, null);
        TextInputLayout tilPrenom = view.findViewById(R.id.tilDialogPrenom);
        TextInputLayout tilNom = view.findViewById(R.id.tilDialogNom);
        TextInputEditText etPrenom = view.findViewById(R.id.etDialogPrenom);
        TextInputEditText etNom = view.findViewById(R.id.etDialogNom);
        etPrenom.setText(user.getPrenom());
        etNom.setText(user.getNom());
        UiUtils.clearErrorOnType(tilPrenom);
        UiUtils.clearErrorOnType(tilNom);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_edit_name)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_button, null)
                .create();
        // Le bouton ne ferme la fenêtre que si la saisie est correcte
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String prenom = UiUtils.text(etPrenom), nom = UiUtils.text(etNom);
            boolean ok = true;
            if (prenom.isEmpty()) { tilPrenom.setError(getString(R.string.error_required)); ok = false; }
            if (nom.isEmpty()) { tilNom.setError(getString(R.string.error_required)); ok = false; }
            if (!ok) return;
            if (userDAO.updateName(userId, nom, prenom)) {
                Toast.makeText(this, R.string.profile_name_updated, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                onResume();
            }
        }));
        dialog.show();
    }

    // ===================== Changer le mot de passe =====================

    private void showChangePassword() {
        View view = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        TextInputLayout tilCurrent = view.findViewById(R.id.tilCurrentPassword);
        TextInputLayout tilNew = view.findViewById(R.id.tilNewPassword);
        TextInputLayout tilConfirm = view.findViewById(R.id.tilConfirmNewPassword);
        TextInputEditText etCurrent = view.findViewById(R.id.etCurrentPassword);
        TextInputEditText etNew = view.findViewById(R.id.etNewPassword);
        TextInputEditText etConfirm = view.findViewById(R.id.etConfirmNewPassword);
        UiUtils.clearErrorOnType(tilCurrent);
        UiUtils.clearErrorOnType(tilNew);
        UiUtils.clearErrorOnType(tilConfirm);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_change_password)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_button, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String current = raw(etCurrent), next = raw(etNew), confirm = raw(etConfirm);
            if (!userDAO.checkPassword(userId, current)) {
                tilCurrent.setError(getString(R.string.error_current_password));
                return;
            }
            if (next.length() < 6) {
                tilNew.setError(getString(R.string.error_password_short));
                return;
            }
            if (next.equals(current)) {
                tilNew.setError(getString(R.string.error_password_same));
                return;
            }
            if (!next.equals(confirm)) {
                tilConfirm.setError(getString(R.string.error_password_mismatch));
                return;
            }
            if (userDAO.updatePassword(userId, next)) {
                Toast.makeText(this, R.string.password_updated, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        }));
        dialog.show();
    }

    // ===================== Déconnexion et suppression du compte =====================

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> goToLogin())
                .show();
    }

    private void showDeleteAccount() {
        View view = getLayoutInflater().inflate(R.layout.dialog_delete_account, null);
        TextInputLayout til = view.findViewById(R.id.tilDeletePassword);
        TextInputEditText et = view.findViewById(R.id.etDeletePassword);
        UiUtils.clearErrorOnType(til);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_account_title)
                .setIcon(R.drawable.ic_delete)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_account_button, null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ContextCompat.getColor(this, R.color.sh_error));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                if (!userDAO.checkPassword(userId, raw(et))) {
                    til.setError(getString(R.string.error_current_password));
                    return;
                }
                if (userDAO.delete(userId)) {
                    Toast.makeText(this, R.string.account_deleted, Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                    goToLogin();
                }
            });
        });
        dialog.show();
    }

    private static String raw(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    private void goToLogin() {
        session.logout();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
