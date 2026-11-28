package com.example.tp4navigation;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;

public class SplashActivity extends AppCompatActivity {

    private static final long TOTAL_SPLASH_MS = 3000; // 3 ثوانٍ إجمالاً
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ValueAnimator stepAnimator;
    private ObjectAnimator shimmerAnim;
    private boolean isNavigating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        View mainView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialCardView cardLogo3D = findViewById(R.id.cardLogo3D);
        MaterialCardView cardProgress3D = findViewById(R.id.cardProgress3D);
        FrameLayout progressTrackContainer = findViewById(R.id.progressTrackContainer);
        View viewProgressFill = findViewById(R.id.viewProgressFill);
        View viewShimmer = findViewById(R.id.viewShimmer);
        View ambientGlow = findViewById(R.id.ambientGlow);
        TextView txtSplashTitle = findViewById(R.id.txtSplashTitle);
        TextView txtSplashStage = findViewById(R.id.txtSplashStage);
        TextView txtProgressPercent = findViewById(R.id.txtProgressPercent);

        float density = getResources().getDisplayMetrics().density;
        cardLogo3D.setCameraDistance(10000f * density);
        cardProgress3D.setCameraDistance(10000f * density);
        txtSplashTitle.setCameraDistance(10000f * density);

        // الحالة الابتدائية 0%
        cardLogo3D.setAlpha(0f);
        cardLogo3D.setScaleX(0.6f);
        cardLogo3D.setScaleY(0.6f);
        cardLogo3D.setRotationY(-30f);
        cardLogo3D.setRotationX(15f);

        txtSplashTitle.setAlpha(0f);
        txtSplashTitle.setTranslationY(25f);

        txtSplashStage.setAlpha(0f);
        cardProgress3D.setAlpha(0f);
        txtProgressPercent.setAlpha(0f);
        txtProgressPercent.setText("0%");

        // دخول 3D سريع وأنيق
        AnimatorSet logoEntry = new AnimatorSet();
        logoEntry.playTogether(
                ObjectAnimator.ofFloat(cardLogo3D, "alpha", 0f, 1f),
                ObjectAnimator.ofFloat(cardLogo3D, "scaleX", 0.6f, 1f),
                ObjectAnimator.ofFloat(cardLogo3D, "scaleY", 0.6f, 1f),
                ObjectAnimator.ofFloat(cardLogo3D, "rotationY", -30f, 0f),
                ObjectAnimator.ofFloat(cardLogo3D, "rotationX", 15f, 0f)
        );
        logoEntry.setDuration(600);
        logoEntry.setInterpolator(new DecelerateInterpolator());
        logoEntry.start();

        ObjectAnimator glowPulseX = ObjectAnimator.ofFloat(ambientGlow, "scaleX", 1f, 1.12f, 1f);
        glowPulseX.setDuration(1500);
        glowPulseX.setRepeatCount(ValueAnimator.INFINITE);
        glowPulseX.start();

        ObjectAnimator glowPulseY = ObjectAnimator.ofFloat(ambientGlow, "scaleY", 1f, 1.12f, 1f);
        glowPulseY.setDuration(1500);
        glowPulseY.setRepeatCount(ValueAnimator.INFINITE);
        glowPulseY.start();

        txtSplashTitle.animate().alpha(1f).translationY(0f).setStartDelay(150).setDuration(500).start();
        txtSplashStage.animate().alpha(1f).setStartDelay(200).setDuration(450).start();
        cardProgress3D.animate().alpha(1f).setStartDelay(200).setDuration(450).start();
        txtProgressPercent.animate().alpha(1f).setStartDelay(200).setDuration(450).start();

        progressTrackContainer.post(() -> {
            int maxWidth = progressTrackContainer.getWidth();

            shimmerAnim = ObjectAnimator.ofFloat(viewShimmer, "translationX", -60f, maxWidth + 40f);
            shimmerAnim.setDuration(900);
            shimmerAnim.setRepeatCount(ValueAnimator.INFINITE);
            shimmerAnim.setInterpolator(new LinearInterpolator());
            shimmerAnim.start();

            // الخطوة 1: يبدأ من 0% ويصل إلى 25%
            animateStep(0, 25, 700, maxWidth, viewProgressFill, cardLogo3D, cardProgress3D, txtProgressPercent, txtSplashStage, () -> {
                // وقفة قصيرة عند 25% ثم يمتلئ إلى 50%
                handler.postDelayed(() -> {
                    if (isNavigating || isFinishing()) return;
                    animateStep(25, 50, 700, maxWidth, viewProgressFill, cardLogo3D, cardProgress3D, txtProgressPercent, txtSplashStage, () -> {
                        // وقفة قصيرة عند 50% ثم يمتلئ إلى 100%
                        handler.postDelayed(() -> {
                            if (isNavigating || isFinishing()) return;
                            animateStep(50, 100, 900, maxWidth, viewProgressFill, cardLogo3D, cardProgress3D, txtProgressPercent, txtSplashStage, () -> {
                                // بعد الوصول إلى 100% يفتح LoginActivity مباشرة
                                handler.postDelayed(this::openLoginScreen, 250);
                            });
                        }, 200);
                    });
                }, 200);
            });
        });
    }

    private void animateStep(
            int fromPercent,
            int toPercent,
            long durationMs,
            int maxWidth,
            View viewProgressFill,
            MaterialCardView cardLogo3D,
            MaterialCardView cardProgress3D,
            TextView txtProgressPercent,
            TextView txtSplashStage,
            Runnable onDone
    ) {
        if (isNavigating || isFinishing()) return;

        if (stepAnimator != null) {
            stepAnimator.cancel();
        }

        stepAnimator = ValueAnimator.ofInt(fromPercent, toPercent);
        stepAnimator.setDuration(durationMs);
        stepAnimator.setInterpolator(new DecelerateInterpolator());

        stepAnimator.addUpdateListener(animation -> {
            int current = (int) animation.getAnimatedValue();

            ViewGroup.LayoutParams params = viewProgressFill.getLayoutParams();
            params.width = (int) ((maxWidth * current) / 100f);
            viewProgressFill.setLayoutParams(params);

            txtProgressPercent.setText(current + "%");

            if (current >= 100) {
                txtSplashStage.setText("Ouverture...");
            } else if (current >= 50) {
                txtSplashStage.setText("Chargement des modules...");
            } else if (current >= 25) {
                txtSplashStage.setText("Initialisation...");
            }

            float tiltY = (float) Math.sin((current / 100f) * Math.PI * 2) * 8f;
            float tiltX = (float) Math.cos((current / 100f) * Math.PI) * 5f;
            cardLogo3D.setRotationY(tiltY);
            cardLogo3D.setRotationX(tiltX);
            cardProgress3D.setRotationX(tiltX * 1.2f);
        });

        stepAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!isNavigating && !isFinishing() && onDone != null) {
                    onDone.run();
                }
            }
        });

        stepAnimator.start();
    }

    private void openLoginScreen() {
        if (isNavigating || isFinishing()) return;
        isNavigating = true;

        if (shimmerAnim != null) {
            shimmerAnim.cancel();
        }
        if (stepAnimator != null) {
            stepAnimator.cancel();
        }

        Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        isNavigating = true;
        handler.removeCallbacksAndMessages(null);
        if (stepAnimator != null) {
            stepAnimator.cancel();
        }
        if (shimmerAnim != null) {
            shimmerAnim.cancel();
        }
        super.onDestroy();
    }
}