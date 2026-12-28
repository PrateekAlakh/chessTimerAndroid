package com.prateekalakh.chesstimer;

import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends ClockScreen {
    private enum Preset {
        BULLET("Bullet", 1, 0), BLITZ_3("Blitz", 3, 2), BLITZ_5("Blitz", 5, 0),
        RAPID_10("Rapid", 10, 0), RAPID_15("Rapid", 15, 10), RAPID_30("Rapid", 30, 0);

        final String format;
        final int minutes, bonus;

        Preset(String format, int minutes, int bonus) {
            this.format = format;
            this.minutes = minutes;
            this.bonus = bonus;
        }
    }

    private final MaterialButton[] buttons = new MaterialButton[Preset.values().length];
    private final EditText[] fields = new EditText[3];

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = box(false);
        page.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(page);
        page.addView(label("♞", 44, MINT));
        page.addView(label("Chess Timer", 36, PAPER));
        heading(page, "QUICK SETUP");
        page.addView(label("Minutes each + bonus seconds per move", 14, MUTED));
        Preset[] presets = Preset.values();
        for (int row = 0; row < 2; row++) {
            LinearLayout bar = box(true);
            for (int i = 0; i < 3; i++) {
                Preset p = presets[row * 3 + i];
                MaterialButton choice = button("", false, v -> {
                    setTime(p.minutes, 0, p.bonus);
                    page.requestFocus();
                    androidx.core.view.WindowCompat.getInsetsController(getWindow(), v)
                            .hide(androidx.core.view.WindowInsetsCompat.Type.ime());
                });
                choice.setSingleLine(false);
                choice.setMaxLines(2);
                choice.setTextSize(15);
                buttons[p.ordinal()] = choice;
                share(bar, choice);
            }
            page.addView(bar, -1, dp(78));
        }
        heading(page, "TIME PER PLAYER");
        LinearLayout controls = box(true);
        String[] names = {"Minutes", "Seconds", "+ sec / move"};
        for (int i = 0; i < fields.length; i++) {
            LinearLayout group = box(false);
            EditText field = fields[i] = new EditText(this);
            field.setId(100 + i);
            field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(i == 0 ? 3 : 2)});
            field.setSelectAllOnFocus(true);
            field.setTextSize(30);
            field.setGravity(Gravity.CENTER);
            field.setContentDescription(names[i]);
            group.addView(field, -1, dp(68));
            group.addView(label(names[i], 14, MUTED));
            share(controls, group);
        }
        page.addView(controls, -1, dp(120));
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updateSelection(); }
        };
        for (EditText field : fields) field.addTextChangedListener(watcher);
        setTime(getPreferences(0).getInt("min", 10), getPreferences(0).getInt("sec", 0),
                getPreferences(0).getInt("inc", 0));
        addSwitch(page, "Vibrate on turn change", HAPTICS);
        addSwitch(page, "Sound when time runs out", SOUND);
        page.addView(button("Prepare clocks", true, v -> prepare()), -1, dp(68));
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        show(scroll);
    }

    private void updateSelection() {
        int minutes = value(0), seconds = value(1), bonus = value(2);
        for (Preset preset : Preset.values()) {
            MaterialButton choice = buttons[preset.ordinal()];
            boolean selected = seconds == 0 && minutes == preset.minutes && bonus == preset.bonus;
            choice.setSelected(selected);
            choice.setBackgroundColor(selected ? MINT : PANEL);
            choice.setTextColor(selected ? INK : PAPER);
            choice.setText((selected ? "✓ " : "") + preset.format + "\n"
                    + preset.minutes + " + " + preset.bonus);
        }
    }

    private void addSwitch(LinearLayout page, String title, String key) {
        SwitchMaterial toggle = new SwitchMaterial(this);
        toggle.setText(title);
        toggle.setTextSize(16);
        toggle.setTextColor(PAPER);
        toggle.setMinHeight(dp(48));
        toggle.setPadding(dp(8), 0, dp(8), 0);
        toggle.setChecked(feedback().getBoolean(key, true));
        toggle.setOnCheckedChangeListener((v, on) -> feedback().edit().putBoolean(key, on).apply());
        page.addView(toggle, -1, -2);
    }

    private void heading(LinearLayout page, String title) {
        TextView text = label(title, 13, MUTED);
        text.setLetterSpacing(.14f);
        text.setPadding(0, dp(16), 0, dp(10));
        page.addView(text);
    }

    private void setTime(int m, int s, int increment) {
        int[] values = {m, s, increment};
        for (int i = 0; i < fields.length; i++) {
            fields[i].setError(null);
            fields[i].setText(String.valueOf(values[i]));
        }
    }

    private int value(int i) {
        String text = fields[i].getText().toString();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    private void prepare() {
        int m = value(0), s = value(1), inc = value(2);
        if (s > 59 || m + s == 0) {
            fields[1].requestFocus();
            fields[1].setError(s > 59 ? "Use 0–59 seconds" : "Choose a positive time");
            return;
        }
        getPreferences(0).edit().putInt("min", m).putInt("sec", s).putInt("inc", inc).apply();
        startActivity(new Intent(this, MainTimer.class)
                .putExtra("time", (60 * m + s) * 1000L).putExtra("increment", inc * 1000L));
    }
}
