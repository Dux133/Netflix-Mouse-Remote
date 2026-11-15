package pl.netflixcursor.xiaomi;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class TestActivity extends Activity {
    @Override protected void onResume() {
        super.onResume();
        getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE).edit()
                .putBoolean("test_open", true).apply();
    }

    @Override protected void onPause() {
        getSharedPreferences(RemoteCursorService.PREFS, MODE_PRIVATE).edit()
                .putBoolean("test_open", false).apply();
        super.onPause();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(40, 30, 40, 30);
        box.setBackgroundColor(Color.rgb(18, 29, 50));
        TextView explanation = new TextView(this);
        explanation.setText("TEST PILOTA XIAOMI\n\nStrzałkami przesuń żółty kursor na przycisk.\nNaciśnij OK, aby wysłać root input tap.\n\nWSTECZ — powrót do menu.");
        explanation.setTextSize(22);
        explanation.setTextColor(Color.WHITE);
        explanation.setGravity(Gravity.CENTER);
        box.addView(explanation);
        Button clickTarget = new Button(this);
        clickTarget.setText("KLIKNIJ MNIE KURSOREM");
        clickTarget.setTextSize(22);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(550, 110);
        params.topMargin = 56;
        box.addView(clickTarget, params);
        clickTarget.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                android.widget.Toast.makeText(TestActivity.this,
                        "SUKCES: kliknięcie przez pilot!", android.widget.Toast.LENGTH_LONG).show();
            }
        });
        setContentView(box);
    }
}
