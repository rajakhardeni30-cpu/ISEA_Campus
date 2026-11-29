package com.example.tp4navigation;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private static final long OTP_DURATION_MS = 5 * 60 * 1000L;

    private TextInputEditText edtFullName, edtEmailRegister, edtPasswordRegister, edtConfirmPassword;
    private Button btnRegister;
    private TextView txtGoToLogin;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);

        edtFullName = findViewById(R.id.edtFullName);
        edtEmailRegister = findViewById(R.id.edtEmailRegister);
        edtPasswordRegister = findViewById(R.id.edtPasswordRegister);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        txtGoToLogin = findViewById(R.id.txtGoToLogin);

        btnRegister.setOnClickListener(v -> {
            String fullName = edtFullName.getText() != null ? edtFullName.getText().toString().trim() : "";
            String email = edtEmailRegister.getText() != null ? edtEmailRegister.getText().toString().trim() : "";
            String password = edtPasswordRegister.getText() != null ? edtPasswordRegister.getText().toString().trim() : "";
            String confirmPassword = edtConfirmPassword.getText() != null ? edtConfirmPassword.getText().toString().trim() : "";

            if (TextUtils.isEmpty(fullName)) {
                edtFullName.setError("Veuillez saisir votre nom complet");
                return;
            }
            if (TextUtils.isEmpty(email) || !email.contains("@")) {
                edtEmailRegister.setError("Email invalide");
                return;
            }
            if (TextUtils.isEmpty(password) || password.length() < 6) {
                edtPasswordRegister.setError("Au moins 6 caractères");
                return;
            }
            if (!password.equals(confirmPassword)) {
                edtConfirmPassword.setError("Les mots de passe ne correspondent pas");
                return;
            }

            if (dbHelper.isEmailExists(email)) {
                edtEmailRegister.setError("Cet email est déjà enregistré");
                return;
            }

            btnRegister.setEnabled(false);
            String otpCode = EmailSender.generateSixDigitOtp();
            long expiryMillis = System.currentTimeMillis() + OTP_DURATION_MS;

            boolean saved = dbHelper.insertOrUpdatePendingUser(fullName, email, password, otpCode, expiryMillis);
            if (!saved) {
                btnRegister.setEnabled(true);
                Toast.makeText(this, "Erreur lors de l'enregistrement", Toast.LENGTH_SHORT).show();
                return;
            }

            EmailSender.sendOtpEmail(email, fullName, otpCode, new EmailSender.SendCallback() {
                @Override
                public void onSuccess() {
                    btnRegister.setEnabled(true);
                    Toast.makeText(RegisterActivity.this, "Code OTP envoyé par e-mail", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(RegisterActivity.this, VerifyOtpActivity.class);
                    intent.putExtra("user_name", fullName);
                    intent.putExtra("user_email", email);
                    startActivity(intent);
                    finish();
                }

                @Override
                public void onError(String errorMessage) {
                    btnRegister.setEnabled(true);
                    Toast.makeText(RegisterActivity.this, "Erreur envoi OTP : " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        txtGoToLogin.setOnClickListener(v -> finish());
    }
}