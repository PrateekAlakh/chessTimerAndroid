package com.prateekalakh.chesstimer;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.google.android.material.button.MaterialButton;

public class MainActivity extends ClockScreen {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = box(false);
        page.setPadding(dp(24), dp(28), dp(24), dp(28));
        scroll.addView(page);
        page.addView(label("♞", 70, MINT));
        page.addView(label("Chess Timer", 36, PAPER));
        page.addView(label("", 26, PAPER));
        mode(page, "Quick game", "Choose a clock and play", true);
        mode(page, "Custom game", "Name players and set each clock", false);
        page.addView(label("", 12, PAPER));
        page.addView(button("Game history", false, v ->
                startActivity(new Intent(this, HistoryActivity.class))), -1, dp(64));
        page.addView(label("Saved only on this phone", 14, MUTED));
        show(scroll);
    }

    private void mode(LinearLayout page, String title, String subtitle, boolean quick) {
        MaterialButton tile = button("", quick, v -> startActivity(
                new Intent(this, SetupActivity.class).putExtra("custom", !quick)));
        android.text.SpannableString text = new android.text.SpannableString(title + "\n" + subtitle);
        text.setSpan(new android.text.style.RelativeSizeSpan(1.5f), 0, title.length(), 0);
        text.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, title.length(), 0);
        tile.setText(text);
        tile.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        tile.setTextSize(15);
        tile.setSingleLine(false);
        tile.setPadding(dp(22), dp(18), dp(16), dp(18));
        tile.setMinHeight(dp(108));
        page.addView(tile, -1, -2);
    }
}
