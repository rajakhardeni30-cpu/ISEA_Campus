package com.example.tp4navigation;

import android.os.Handler;
import android.os.Looper;

import java.util.Properties;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailSender {

    // 1. غيّر هذا إلى بريد Gmail الخاص بك
    private static final String SENDER_EMAIL = "samigmhamdi277777@gmail.com";

    // 2. غيّر هذا إلى رمز App Password المكوّن من 16 حرفاً من حساب Google
    private static final String SENDER_APP_PASSWORD = "eyplbevxnqasmwon";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface SendCallback {
        void onSuccess();
        void onError(String errorMessage);
    }

    public static String generateSixDigitOtp() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }

    public static void sendOtpEmail(String recipientEmail, String fullName, String otpCode, SendCallback callback) {
        EXECUTOR.execute(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_APP_PASSWORD);
                    }
                });

                MimeMessage message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SENDER_EMAIL, "ISAE Campus"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
                message.setSubject("Code de vérification ISAE Campus");

                String htmlBody = "<div style='font-family:Arial,sans-serif;padding:20px;background:#f4f6fa;'>"
                        + "<div style='max-width:460px;margin:auto;background:#ffffff;border-radius:12px;padding:24px;'>"
                        + "<h2 style='color:#1D4ED8;margin-top:0;'>ISAE Campus</h2>"
                        + "<p>Bonjour <b>" + escapeHtml(fullName) + "</b>,</p>"
                        + "<p>Voici votre code de vérification à 6 chiffres pour activer votre compte étudiant :</p>"
                        + "<div style='font-size:28px;font-weight:bold;letter-spacing:6px;color:#1E1E24;"
                        + "background:#EFF6FF;padding:14px;text-align:center;border-radius:8px;margin:18px 0;'>"
                        + otpCode + "</div>"
                        + "<p style='color:#6B7280;font-size:13px;'>Ce code est valable pendant 5 minutes.</p>"
                        + "</div></div>";

                message.setContent(htmlBody, "text/html; charset=utf-8");
                Transport.send(message);

                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onSuccess();
                });
            } catch (MessagingException | java.io.UnsupportedEncodingException e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Échec de l'envoi de l'e-mail";
                MAIN_HANDLER.post(() -> {
                    if (callback != null) callback.onError(msg);
                });
            }
        });
    }

    private static String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}