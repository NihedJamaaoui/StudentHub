package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import tn.isims.studenthubtn.tp.studenthub.dao.UserDAO;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;
import tn.isims.studenthubtn.tp.studenthub.utils.Validator;

import androidx.core.content.ContextCompat;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import android.widget.TextView;

public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilPrenom, tilNom, tilEmail, tilPassword, tilConfirm;
    private TextInputEditText etPrenom, etNom, etEmail, etPassword, etConfirm;
    private UserDAO userDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Pas de flèche retour : le lien « Se connecter » en bas ramène déjà à la connexion

        tilPrenom = findViewById(R.id.tilPrenom);
        tilNom = findViewById(R.id.tilNom);
        tilEmail = findViewById(R.id.tilRegEmail);
        tilPassword = findViewById(R.id.tilRegPassword);
        tilConfirm = findViewById(R.id.tilRegPasswordConfirm);
        etPrenom = findViewById(R.id.etPrenom);
        etNom = findViewById(R.id.etNom);
        etEmail = findViewById(R.id.etRegEmail);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirm = findViewById(R.id.etRegPasswordConfirm);
        MaterialButton btnCreate = findViewById(R.id.btnCreateAccount);
        MaterialButton btnLogin = findViewById(R.id.tvLoginLink);

        for (TextInputLayout til : new TextInputLayout[]{tilPrenom, tilNom, tilEmail, tilPassword, tilConfirm}) {
            UiUtils.clearErrorOnType(til);
        }

        userDAO = new UserDAO(this);

        btnCreate.setOnClickListener(v -> register());
        setupStrengthMeter();
        etConfirm.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                register();
                return true;
            }
            return false;
        });

        // "Deja un compte ? Se connecter" -> retour a l'ecran de connexion
        btnLogin.setOnClickListener(v -> finish());
    }

    private void register() {
        String prenom = UiUtils.text(etPrenom);
        String nom = UiUtils.text(etNom);
        String email = UiUtils.text(etEmail);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        String confirm = etConfirm.getText() == null ? "" : etConfirm.getText().toString();

        View firstError = null;

        if (prenom.isEmpty()) {
            tilPrenom.setError(getString(R.string.error_required));
            firstError = etPrenom;
        } else if (!Validator.isValidName(prenom)) {
            tilPrenom.setError(getString(R.string.error_name_invalid));
            firstError = etPrenom;
        }
        if (nom.isEmpty()) {
            tilNom.setError(getString(R.string.error_required));
            if (firstError == null) firstError = etNom;
        } else if (!Validator.isValidName(nom)) {
            tilNom.setError(getString(R.string.error_name_invalid));
            if (firstError == null) firstError = etNom;
        }
        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_required));
            if (firstError == null) firstError = etEmail;
        } else if (!Validator.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            if (firstError == null) firstError = etEmail;
        } else if (userDAO.emailExists(email)) {
            tilEmail.setError(getString(R.string.error_email_used));
            if (firstError == null) firstError = etEmail;
        }
        // TP 8 : mot de passe d'au moins 8 caractères avec lettres ET chiffres
        if (!Validator.isStrongEnough(password)) {
            tilPassword.setError(getString(R.string.error_password_weak));
            if (firstError == null) firstError = etPassword;
        }
        if (!confirm.equals(password)) {
            tilConfirm.setError(getString(R.string.error_password_mismatch));
            if (firstError == null) firstError = etConfirm;
        }

        if (firstError != null) {
            firstError.requestFocus();
            return;
        }

        long id = userDAO.register(new User(nom, prenom, email, password));
        if (id != -1) {
            // Compte cree : on connecte directement l'utilisateur
            new SessionManager(this).setUserId((int) id);
            Toast.makeText(this, R.string.account_created, Toast.LENGTH_SHORT).show();
            Intent i = new Intent(this, HomeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        } else {
            Toast.makeText(this, R.string.error_register, Toast.LENGTH_SHORT).show();
        }
    }

    /** Indicateur de robustesse du mot de passe, mis à jour à chaque lettre tapée. */
    private void setupStrengthMeter() {
        LinearProgressIndicator bar = findViewById(R.id.progressPasswordStrength);
        TextView label = findViewById(R.id.tvPasswordStrength);
        int[] labels = {R.string.strength_weak, R.string.strength_fair, R.string.strength_good, R.string.strength_strong};
        int[] colors = {R.color.sh_priority_high, R.color.sh_priority_medium, R.color.sh_status_progress, R.color.sh_status_done};

        etPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String pwd = s.toString();
                boolean empty = pwd.isEmpty();
                bar.setVisibility(empty ? View.GONE : View.VISIBLE);
                label.setVisibility(empty ? View.GONE : View.VISIBLE);
                if (empty) return;
                int level = Validator.passwordStrength(pwd);
                int color = ContextCompat.getColor(RegisterActivity.this, colors[level]);
                bar.setProgressCompat((level + 1) * 25, true);
                bar.setIndicatorColor(color);
                label.setText(getString(R.string.password_strength_label, getString(labels[level])));
                label.setTextColor(color);
            }
        });
    }
}
