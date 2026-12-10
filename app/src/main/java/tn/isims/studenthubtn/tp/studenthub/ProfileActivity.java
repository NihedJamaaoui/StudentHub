package tn.isims.studenthubtn.tp.studenthub;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import tn.isims.studenthubtn.tp.studenthub.data.DataTransfer;
import tn.isims.studenthubtn.tp.studenthub.reminders.ReminderReceiver;
import tn.isims.studenthubtn.tp.studenthub.reminders.ReminderScheduler;
import tn.isims.studenthubtn.tp.studenthub.utils.AppPrefs;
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
import tn.isims.studenthubtn.tp.studenthub.utils.Validator;

/**
 * Mon profil : gestion du compte et de l'accès de chaque utilisateur.
 * - modifier son nom ;
 * - changer son mot de passe (l'ancien est demandé) ;
 * - se déconnecter ;
 * - supprimer son compte (mot de passe demandé ; matières et tâches supprimées avec lui).
 * TP 8 : préférences (rappels quotidiens, thème) et « Mes données »
 * (export CSV, sauvegarde et restauration JSON). Les lectures/écritures de fichiers
 * se font sur un fil d'exécution secondaire pour ne pas bloquer l'interface.
 */
public class ProfileActivity extends AppCompatActivity {

    private UserDAO userDAO;
    private SessionManager session;
    private int userId;
    private User user;

    private TextView tvAvatar, tvName, tvEmail, tvStatSubjects, tvStatTasks, tvStatDone, tvCompletion;
    private LinearProgressIndicator progress;
    private MaterialSwitch switchReminders;
    private View btnTestReminder;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    // ----- Résultats des écrans système (permission, choix de fichier) -----
    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) enableReminders();
                else {
                    switchReminders.setChecked(false);
                    Toast.makeText(this, R.string.reminders_permission_denied, Toast.LENGTH_LONG).show();
                }
            });
    private final ActivityResultLauncher<String> createCsv =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) exportCsv(uri);
            });
    private final ActivityResultLauncher<String> createBackup =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) exportBackup(uri);
            });
    private final ActivityResultLauncher<String[]> openBackup =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) confirmRestore(uri);
            });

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

        // ----- TP 8 : préférences -----
        switchReminders = findViewById(R.id.switchReminders);
        btnTestReminder = findViewById(R.id.btnTestReminder);
        switchReminders.setChecked(AppPrefs.remindersEnabled(this));
        btnTestReminder.setVisibility(switchReminders.isChecked() ? View.VISIBLE : View.GONE);
        switchReminders.setOnCheckedChangeListener((b, checked) -> {
            if (!b.isPressed()) return;            // changement fait par le code
            if (checked) askNotificationPermissionThenEnable();
            else disableReminders();
        });
        findViewById(R.id.rowReminders).setOnClickListener(v -> switchReminders.performClick());
        btnTestReminder.setOnClickListener(v -> {
            if (!ReminderReceiver.showSummary(this, true)) {
                Toast.makeText(this, R.string.reminders_permission_denied, Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.rowTheme).setOnClickListener(v -> showThemeDialog());
        ((TextView) findViewById(R.id.rowThemeSubtitle)).setText(themeLabel(AppPrefs.themeMode(this)));

        // ----- TP 8 : mes données -----
        String stamp = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        findViewById(R.id.rowExportCsv).setOnClickListener(v -> createCsv.launch("studenthub-taches-" + stamp + ".csv"));
        findViewById(R.id.rowBackup).setOnClickListener(v -> createBackup.launch("studenthub-sauvegarde-" + stamp + ".json"));
        findViewById(R.id.rowRestore).setOnClickListener(v ->
                openBackup.launch(new String[]{"application/json", "text/plain", "application/octet-stream"}));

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
            if (!Validator.isValidName(prenom)) {
                tilPrenom.setError(getString(prenom.isEmpty() ? R.string.error_required : R.string.error_name_invalid));
                ok = false;
            }
            if (!Validator.isValidName(nom)) {
                tilNom.setError(getString(nom.isEmpty() ? R.string.error_required : R.string.error_name_invalid));
                ok = false;
            }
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
            if (!Validator.isStrongEnough(next)) {
                tilNew.setError(getString(R.string.error_password_weak));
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

    // ===================== TP 8 : rappels =====================

    private void askNotificationPermissionThenEnable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            enableReminders();
        }
    }

    private void enableReminders() {
        AppPrefs.setRemindersEnabled(this, true);
        ReminderScheduler.schedule(this);
        switchReminders.setChecked(true);
        btnTestReminder.setVisibility(View.VISIBLE);
        Toast.makeText(this, R.string.reminders_enabled, Toast.LENGTH_SHORT).show();
    }

    private void disableReminders() {
        AppPrefs.setRemindersEnabled(this, false);
        ReminderScheduler.cancel(this);
        btnTestReminder.setVisibility(View.GONE);
        Toast.makeText(this, R.string.reminders_disabled, Toast.LENGTH_SHORT).show();
    }

    // ===================== TP 8 : thème =====================

    private static final int[] THEME_MODES = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};

    private String themeLabel(int mode) {
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) return getString(R.string.theme_light);
        if (mode == AppCompatDelegate.MODE_NIGHT_YES) return getString(R.string.theme_dark);
        return getString(R.string.theme_system);
    }

    private void showThemeDialog() {
        String[] names = {getString(R.string.theme_system), getString(R.string.theme_light), getString(R.string.theme_dark)};
        int current = AppPrefs.themeMode(this);
        int checked = current == AppCompatDelegate.MODE_NIGHT_NO ? 1 : current == AppCompatDelegate.MODE_NIGHT_YES ? 2 : 0;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.theme_title)
                .setIcon(R.drawable.ic_palette)
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    d.dismiss();
                    if (which != checked) AppPrefs.setThemeMode(this, THEME_MODES[which]);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ===================== TP 8 : export, sauvegarde, restauration =====================

    private String[] csvHeader() {
        return new String[]{getString(R.string.csv_title), getString(R.string.csv_subject), getString(R.string.csv_due),
                getString(R.string.csv_priority), getString(R.string.csv_status), getString(R.string.csv_description)};
    }

    private void exportCsv(Uri uri) {
        String[] header = csvHeader();
        io.execute(() -> {
            boolean ok = writeText(uri, new DataTransfer(this).exportTasksCsv(userId, header));
            main.post(() -> Toast.makeText(this, ok ? R.string.export_done : R.string.export_error,
                    Toast.LENGTH_LONG).show());
        });
    }

    private void exportBackup(Uri uri) {
        io.execute(() -> {
            boolean ok;
            try {
                ok = writeText(uri, new DataTransfer(this).exportBackupJson(userId));
            } catch (Exception e) {
                ok = false;
            }
            boolean done = ok;
            main.post(() -> Toast.makeText(this, done ? R.string.backup_done : R.string.export_error,
                    Toast.LENGTH_LONG).show());
        });
    }

    private void confirmRestore(Uri uri) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.restore_title)
                .setIcon(R.drawable.ic_restore)
                .setMessage(R.string.restore_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.restore_button, (d, w) -> restore(uri))
                .show();
    }

    private void restore(Uri uri) {
        io.execute(() -> {
            String message;
            try {
                String json = readText(uri);
                DataTransfer.RestoreResult r = new DataTransfer(this).restoreBackupJson(userId, json);
                message = getString(R.string.restore_done, r.subjectsAdded, r.tasksAdded, r.gradesAdded, r.skipped);
            } catch (Exception e) {
                message = getString(R.string.restore_error);
            }
            String m = message;
            main.post(() -> {
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.restore_title)
                        .setMessage(m)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                refresh();
            });
        });
    }

    private boolean writeText(Uri uri, String text) {
        try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) return false;
            out.write(text.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String readText(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
                if (sb.length() > 5_000_000) throw new IllegalArgumentException("file too large");
            }
            return sb.toString();
        }
    }

    @Override
    protected void onDestroy() {
        io.shutdown();
        super.onDestroy();
    }

    private void goToLogin() {
        session.logout();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
