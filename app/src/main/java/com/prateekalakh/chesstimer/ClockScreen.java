package com.prateekalakh.chesstimer;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;

abstract class ClockScreen extends AppCompatActivity {
    static final String HAPTICS = "turnHaptics", SOUND = "timeoutSound";

    android.content.SharedPreferences feedback() {
        return getSharedPreferences("feedback", MODE_PRIVATE);
    }

    static final int INK = 0xff101917, PANEL = 0xff253531, MINT = 0xffa1e9c1,
            PAPER = 0xfff3f5ec, MUTED = 0xffb6c9c0, CORAL = 0xffffac94;

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    void show(View root) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        root.setBackgroundColor(INK);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets safe = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        setContentView(root);
    }

    LinearLayout box(boolean horizontal) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        return layout;
    }

    void share(LinearLayout parent, View child) {
        boolean row = parent.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(row ? 0 : -1, row ? -1 : 0, 1);
        int gap = dp(4);
        params.setMargins(gap, gap, gap, gap);
        parent.addView(child, params);
    }

    TextView label(String title, int size, int color) {
        TextView text = new TextView(this);
        text.setText(title);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        return text;
    }

    MaterialButton button(String title, boolean primary, View.OnClickListener action) {
        MaterialButton b = new MaterialButton(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setCornerRadius(dp(16));
        b.setBackgroundColor(primary ? MINT : PANEL);
        b.setTextColor(primary ? INK : PAPER);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setOnClickListener(action);
        return b;
    }
}
