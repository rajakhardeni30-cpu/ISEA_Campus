package com.example.tp4navigation;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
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

import java.util.Locale;

public class VerifyOtpActivity extends AppCompatActivity {

    private static final long OTP_DURATION_MS = 5 * 60 * 1000L;

    private TextInputEditText edtOtpCode;
    private Button btnVerifyOtp;
    private TextView txtOtpSubtitle, txtTimer, txtResendOtp;

    private DatabaseHelper dbHelper;
    private String userName;
    private String userEmail;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_verify_otp);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        userName = getIntent().getStringExtra("user_name");
        userEmail = getIntent().getStringExtra("user_email");

        edtOtpCode = findViewById(R.id.edtOtpCode);
        btnVerifyOtp = findViewById(R.id.btnVerifyOtp);
        txtOtpSubtitle = findViewById(R.id.txtOtpSubtitle);
        txtTimer = findViewById(R.id.txtTimer);
        txtResendOtp = findViewById(R.id.txtResendOtp);

        if (userEmail != null) {
            txtOtpSubtitle.setText("Code envoyé à : " + userEmail);
        }

        startCountdown();

        btnVerifyOtp.setOnClickListener(v -> {
            String enteredCode = edtOtpCode.getText() != null ? edtOtpCode.getText().toString().trim() : "";
            if (enteredCode.length() != 6 || TextUtils.isEmpty(userEmail)) {
                edtOtpCode.setError("Saisissez le code à 6 chiffres");
                return;
            }

            boolean activated = dbHelper.verifyAndActivateUser(userEmail, enteredCode);
            if (activated) {
                if (timer != null) timer.cancel();
                Toast.makeText(this, "Compte activé avec succès !", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(VerifyOtpActivity.this, MainActivity.class);
                intent.putExtra("user_name", userName != null ? userName : dbHelper.getUserFullName(userEmail));
                intent.putExtra("user_email", userEmail);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            } else {
                edtOtpCode.setError("Code incorrect ou expiré");
            }
        });

        txtResendOtp.setOnClickListener(v -> {
            if (userEmail == null) return;
            txtResendOtp.setEnabled(false);
            String newOtp = EmailSender.generateSixDigitOtp();
            long newExpiry = System.currentTimeMillis() + OTP_DURATION_MS;
            dbHelper.updateOtp(userEmail, newOtp, newExpiry);

            EmailSender.sendOtpEmail(userEmail, userName != null ? userName : "Étudiant", newOtp, new EmailSender.SendCallback() {
                @Override
                public void onSuccess() {
                    txtResendOtp.setEnabled(true);
                    startCountdown();
                    Toast.makeText(VerifyOtpActivity.this, "Nouveau code envoyé !", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String errorMessage) {
                    txtResendOtp.setEnabled(true);
                    Toast.makeText(VerifyOtpActivity.this, "Erreur : " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void startCountdown() {
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(OTP_DURATION_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalSeconds = millisUntilFinished / 1000;
                long minutes = totalSeconds / 60;
                long seconds = totalSeconds % 60;
                txtTimer.setText(String.format(Locale.getDefault(), "Expire dans %02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                txtTimer.setText("Code expiré, cliquez sur Renvoyer");
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }
}