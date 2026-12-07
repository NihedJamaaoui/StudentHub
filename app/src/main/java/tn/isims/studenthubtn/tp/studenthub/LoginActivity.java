package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import tn.isims.studenthubtn.tp.studenthub.dao.UserDAO;
import tn.isims.studenthubtn.tp.studenthub.model.User;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private UserDAO userDAO;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        userDAO = new UserDAO(this);
        session = new SessionManager(this);

        // Deja connecte ? On va directement a l'accueil (pas besoin de se reconnecter)
        if (session.isLoggedIn() && userDAO.findById(session.getUserId()) != null) {
            goToHome();
            return;
        }

        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnRegister = findViewById(R.id.tvRegisterLink);
        MaterialButton btnLangue = findViewById(R.id.btnLangue);

        UiUtils.clearErrorOnType(tilEmail);
        UiUtils.clearErrorOnType(tilPassword);

        btnLogin.setOnClickListener(v -> login());

        // Touche "OK" du clavier sur le mot de passe = se connecter
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });

        btnRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        btnLangue.setOnClickListener(v -> UiUtils.showLanguageDialog(this));
    }

    private void login() {
        String email = UiUtils.text(etEmail);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        boolean ok = true;
        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_required));
            ok = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_required));
            ok = false;
        }
        if (!ok) return;

        User u = userDAO.login(email, password);
        if (u != null) {
            UiUtils.hideKeyboard(this);
            session.setUserId(u.getId());
            goToHome();
        } else {
            tilPassword.setError(getString(R.string.error_login_failed));
            etPassword.setText("");
            etPassword.requestFocus();
        }
    }

    private void goToHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
