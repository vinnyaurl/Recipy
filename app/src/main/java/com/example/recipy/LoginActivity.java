package com.example.recipy;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.util.SimpleTextWatcher;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.example.recipy.util.InsetsHelper;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private LinearLayout layoutError;
    private TextView tvError;

    private DatabaseHelper db;
    private SessionManager session;

    private final ActivityResultLauncher<Intent> registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String email = result.getData().getStringExtra(RegisterActivity.EXTRA_EMAIL);
                    if (email != null) {
                        etEmail.setText(email);
                    }
                    etPassword.setText("");
                    etPassword.requestFocus();
                    hideError();
                    Toast.makeText(this, R.string.toast_account_created, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.enableEdgeToEdge(this);

        session = new SessionManager(this);
        if (session.isLoggedIn()) {
            openMain();
            return;
        }

        setContentView(R.layout.activity_login);
        InsetsHelper.applyPadding(findViewById(R.id.scrollLogin), true);
        db = DatabaseHelper.getInstance(this);

        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        layoutError = findViewById(R.id.layoutLoginError);
        tvError = findViewById(R.id.tvLoginError);
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoToRegister = findViewById(R.id.tvGoToRegister);

        SimpleTextWatcher clearErrorWatcher = new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                hideError();
            }
        };
        etEmail.addTextChangedListener(clearErrorWatcher);
        etPassword.addTextChangedListener(clearErrorWatcher);

        etPassword.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvGoToRegister.setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String email = textOf(etEmail).trim();
        String password = textOf(etPassword);

        if (email.isEmpty()) {
            showError(R.string.error_email_empty);
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError(R.string.error_email_invalid);
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showError(R.string.error_password_empty);
            etPassword.requestFocus();
            return;
        }

        int status = db.login(email, password);
        switch (status) {
            case DatabaseHelper.LOGIN_OK:
                session.saveSession(email, db.getUserName(email));
                openMain();
                break;
            case DatabaseHelper.LOGIN_NO_ACCOUNT:
                showError(R.string.error_account_not_found);
                break;
            default:
                showError(R.string.error_wrong_password);
                break;
        }
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showError(@StringRes int messageRes) {
        tvError.setText(messageRes);
        layoutError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        if (layoutError != null && layoutError.getVisibility() != View.GONE) {
            layoutError.setVisibility(View.GONE);
        }
    }

    private static String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}