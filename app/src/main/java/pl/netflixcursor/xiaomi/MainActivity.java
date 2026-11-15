package pl.netflixcursor.xiaomi;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(11, 20, 39);
    private static final int CARD = Color.rgb(24, 40, 67);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(181, 195, 218);
    private TextView serviceStatus;
    private TextView activeStatus;
    private TextView speedStatus;
    private Button enabledButton;

    private int dp(float n) {
        return (int) (getResources().getDisplayMetrics().density * n + .5f);
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        return result;
    }

    private TextView label(String text, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(sp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void add(LinearLayout box, View child, int marginTop) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(marginTop);
        box.addView(child, params);
    }

    private Button button(String caption, final Runnable click) {
        Button button = new Button(this);
        button.setText(caption);
        button.setAllCaps(false);
        button.setTextSize(18);
        button.setTextColor(WHITE);
        button.setBackground(background(Color.rgb(45, 79, 130), 12));
        button.setPadding(dp(16), dp(12), dp(16), dp(12));
        button.setFocusable(true);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { click.run(); }
        });
        button.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View view, boolean focus) {
                view.setBackground(background(focus ? Color.rgb(37, 130, 191)
                        : Color.rgb(45, 79, 130), 12));
            }
        });
        return button;
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(40), dp(28), dp(40), dp(32));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(root);

        TextView title = label("NETFLIX  •  MOUSE REMOTE", 25, WHITE, true);
        title.setGravity(Gravity.CENTER);
        add(root, title, 3);
        TextView subtitle = label("Pilot Xiaomi → widoczny kursor → kliknięcie", 17, MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        add(root, subtitle, 8);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(17), dp(22), dp(22));
        panel.setBackground(background(CARD, 17));
        add(root, panel, 20);
        serviceStatus = label("Usługa dostępności: sprawdzanie...", 18, WHITE, true);
        add(panel, serviceStatus, 0);
        activeStatus = label("Tryb kursora: ...", 17, MUTED, false);
        add(panel, activeStatus, 10);
        speedStatus = label("Krok kursora: ...", 17, MUTED, false);
        add(panel, speedStatus, 6);

        add(root, button("1. Włącz usługę kursora (ustawienia)", new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        }), 16);
        enabledButton = button("2. Włącz / wyłącz sterowanie", new Runnable() {
            @Override public void run() {
                boolean active = getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE)
                        .getBoolean(RemoteCursorService.KEY_ENABLED, true);
                getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE).edit()
                        .putBoolean(RemoteCursorService.KEY_ENABLED, !active).apply();
                refreshStatus();
            }
        });
        add(root, enabledButton, 10);

        add(root, button("3. Testuj kursor i kliknięcie", new Runnable() {
            @Override public void run() { startActivity(new Intent(MainActivity.this, TestActivity.class)); }
        }), 10);
        add(root, button("4. Uruchom Netflix", new Runnable() {
            @Override public void run() {
                Intent launch = getPackageManager().getLaunchIntentForPackage("com.netflix.mediaclient");
                if (launch != null) startActivity(launch);
                else showMessage("Nie znaleziono com.netflix.mediaclient");
            }
        }), 10);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button less = button("− Wolniej", new Runnable() {
            @Override public void run() { changeStep(-20); }
        });
        Button more = button("+ Szybciej", new Runnable() {
            @Override public void run() { changeStep(20); }
        });
        LinearLayout.LayoutParams each = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        controls.addView(less, each);
        LinearLayout.LayoutParams other = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        other.leftMargin = dp(12);
        controls.addView(more, other);
        add(root, controls, 12);

        TextView info = label("Obsługa: strzałki przesuwają kursor, OK klika. " +
                "WSTECZ i HOME pozostają standardowe. Kursor znika po 6,5 s bez ruchu. " +
                "Po wyjściu z Netflixa pilot wraca do normalnego działania. " +
                "Wymagane: root Magisk oraz włączona usługa dostępności.", 15, MUTED, false);
        info.setLineSpacing(dp(3), 1f);
        add(root, info, 18);
        setContentView(scroll);
    }

    private void showMessage(String text) {
        android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_LONG).show();
    }

    private void changeStep(int delta) {
        android.content.SharedPreferences prefs = getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE);
        int old = prefs.getInt(RemoteCursorService.KEY_STEP, 80);
        prefs.edit().putInt(RemoteCursorService.KEY_STEP,
                Math.max(20, Math.min(240, old + delta))).apply();
        refreshStatus();
    }

    private void refreshStatus() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean access = enabled != null && enabled.contains(
                "pl.netflixcursor.xiaomi.RemoteCursorService");
        serviceStatus.setText("Usługa dostępności: " + (access ? "AKTYWNA ✓" : "NIEAKTYWNA"));
        serviceStatus.setTextColor(access ? Color.rgb(100, 240, 170) : Color.rgb(255, 193, 120));
        boolean active = getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE)
                .getBoolean(RemoteCursorService.KEY_ENABLED, true);
        activeStatus.setText("Tryb kursora: " + (active ? "WŁĄCZONY" : "WYŁĄCZONY"));
        speedStatus.setText("Krok kursora: " + getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE)
                .getInt(RemoteCursorService.KEY_STEP, 80) + " px");
        enabledButton.setText(active ? "2. Wyłącz sterowanie kursorem" : "2. Włącz sterowanie kursorem");
    }

    @Override protected void onResume() {
        super.onResume();
        getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE).edit()
                .putBoolean("test_open", false).apply();
        refreshStatus();
    }
}
