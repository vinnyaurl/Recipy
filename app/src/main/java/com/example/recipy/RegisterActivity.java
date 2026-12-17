package com.example.recipy;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.util.SimpleTextWatcher;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.example.recipy.util.InsetsHelper;

public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";

    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirmPassword;
    private LinearLayout layoutError;
    private TextView tvError;

    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.enableEdgeToEdge(this);
        setContentView(R.layout.activity_register);
        InsetsHelper.applyPadding(findViewById(R.id.scrollRegister), true);

        db = DatabaseHelper.getInstance(this);

        etName = findViewById(R.id.etRegisterName);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);
        etConfirmPassword = findViewById(R.id.etRegisterConfirmPassword);
        layoutError = findViewById(R.id.layoutRegisterError);
        tvError = findViewById(R.id.tvRegisterError);
        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView tvGoToLogin = findViewById(R.id.tvGoToLogin);

        SimpleTextWatcher clearErrorWatcher = new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                hideError();
            }
        };
        etName.addTextChangedListener(clearErrorWatcher);
        etEmail.addTextChangedListener(clearErrorWatcher);
        etPassword.addTextChangedListener(clearErrorWatcher);
        etConfirmPassword.addTextChangedListener(clearErrorWatcher);

        etConfirmPassword.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });

        btnRegister.setOnClickListener(v -> attemptRegister());
        btnBack.setOnClickListener(v -> finish());
        tvGoToLogin.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = textOf(etName).trim();
        String email = textOf(etEmail).trim();
        String password = textOf(etPassword);
        String confirm = textOf(etConfirmPassword);

        if (name.isEmpty()) {
            showError(R.string.error_name_empty);
            etName.requestFocus();
            return;
        }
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
        if (confirm.isEmpty()) {
            showError(R.string.error_confirm_empty);
            etConfirmPassword.requestFocus();
            return;
        }
        if (!password.equals(confirm)) {
            showError(R.string.error_password_mismatch);
            etConfirmPassword.requestFocus();
            return;
        }

        int result = db.registerUser(name, email, password);
        switch (result) {
            case DatabaseHelper.REGISTER_OK:
                Intent data = new Intent();
                data.putExtra(EXTRA_EMAIL, email);
                setResult(RESULT_OK, data);
                finish();
                break;
            case DatabaseHelper.REGISTER_EMAIL_TAKEN:
                showError(R.string.error_email_taken);
                etEmail.requestFocus();
                break;
            default:
                showError(R.string.error_register_failed);
                break;
        }
    }

    private void showError(@StringRes int messageRes) {
        tvError.setText(messageRes);
        layoutError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        if (layoutError.getVisibility() != View.GONE) {
            layoutError.setVisibility(View.GONE);
        }
    }

    private static String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}