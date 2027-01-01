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
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class SetupActivity extends ClockScreen {
    private boolean custom;
    private android.widget.AutoCompleteTextView white, black;
    private SwitchMaterial same, save;
    private final EditText[] secondClock = new EditText[2];
    private TextView timeHeading;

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
        custom = getIntent().getBooleanExtra("custom", false);
        page.addView(button("‹  Home", false, v -> finish()), -1, dp(56));
        page.addView(label(custom ? "Custom game" : "Quick game", 30, PAPER));
        if (custom) players(page);
        heading(page, "QUICK SETUP");
        page.addView(label("Minutes each + bonus seconds per move", 14, MUTED));
        Preset[] presets = Preset.values();
        for (int row = 0; row < 2; row++) {
            LinearLayout bar = box(true);
            for (int i = 0; i < 3; i++) {
                Preset p = presets[row * 3 + i];
                MaterialButton choice = button("", false, v -> {
                    if (custom) same.setChecked(true);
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
        timeHeading = heading(page, "TIME PER PLAYER");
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
        setTime(getSharedPreferences(custom ? "Custom" : "MainActivity", 0).getInt("min", 10), getSharedPreferences(custom ? "Custom" : "MainActivity", 0).getInt("sec", 0),
                getSharedPreferences(custom ? "Custom" : "MainActivity", 0).getInt("inc", 0));
        if (custom) customOptions(page);
        addSwitch(page, "Vibrate on turn change", HAPTICS);
        addSwitch(page, "Sound when time runs out", SOUND);
        page.addView(button("Prepare clocks", true, v -> prepare()), -1, dp(68));
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        show(scroll);
        if (state == null) scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private android.widget.AutoCompleteTextView nameField(int id, String colour) {
        android.widget.AutoCompleteTextView field = new android.widget.AutoCompleteTextView(this);
        field.setHint(colour + " player");
        field.setContentDescription(colour + " player");
        field.setId(id);
        field.setSingleLine(true);
        field.setThreshold(1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            field.setImeOptions(field.getImeOptions() | android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        }
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        if (android.os.Build.VERSION.SDK_INT >= 26) field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return field;
    }

    private void players(LinearLayout page) {
        white = nameField(110, "White");
        black = nameField(111, "Black");
        for (EditText field : new EditText[]{white, black}) {
            LinearLayout row = box(true);
            row.addView(label(field == white ? "White" : "Black", 16, MUTED), dp(72), -2);
            share(row, field);
            page.addView(row, -1, dp(60));
        }
        LinearLayout colours = box(true);
        share(colours, button("Swap colours", false, v -> swap()));
        share(colours, button("Randomise", false, v -> {
            if (new java.util.Random().nextBoolean()) swap();
            android.widget.Toast.makeText(this, "Colours assigned", android.widget.Toast.LENGTH_SHORT).show();
        }));
        page.addView(colours, -1, dp(62));
        HistoryStore.run(this, db -> {
            java.util.List<String> names = db.names();
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                for (android.widget.AutoCompleteTextView field : new android.widget.AutoCompleteTextView[]{white, black})
                    field.setAdapter(new android.widget.ArrayAdapter<>(this,
                            android.R.layout.simple_dropdown_item_1line, names));
            });
        });
    }

    private void swap() {
        String first = white.getText().toString();
        white.setText(black.getText().toString(), false);
        black.setText(first, false);
    }

    private SwitchMaterial option(int id, String text) {
        SwitchMaterial option = new SwitchMaterial(this);
        option.setId(id);
        option.setText(text);
        option.setTextColor(PAPER);
        option.setTextSize(16);
        option.setChecked(true);
        option.setMinHeight(dp(48));
        return option;
    }

    private void customOptions(LinearLayout page) {
        same = option(112, "Same time for both players");
        page.addView(same, -1, -2);
        LinearLayout row = box(true);
        row.addView(label("Black", 16, MUTED));
        for (int i = 0; i < 2; i++) {
            EditText field = secondClock[i] = new EditText(this);
            field.setId(113 + i);
            field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(i == 0 ? 3 : 2)});
            field.setSelectAllOnFocus(true);
            field.setGravity(Gravity.CENTER);
            field.setContentDescription(i == 0 ? "Black minutes" : "Black seconds");
            share(row, field);
            row.addView(label(i == 0 ? "min" : "sec", 14, MUTED));
        }
        row.setVisibility(View.GONE);
        same.setOnCheckedChangeListener((v, checked) -> {
            row.setVisibility(checked ? View.GONE : View.VISIBLE);
            timeHeading.setText(checked ? "TIME PER PLAYER" : "WHITE TIME  ·  SHARED BONUS");
            if (!checked) for (int i = 0; i < 2; i++)
                secondClock[i].setText(fields[i].getText().toString());
            updateSelection();
        });
        page.addView(row, -1, dp(68));
        save = option(115, "Save to history on this phone");
        page.addView(save, -1, -2);
    }

    private void updateSelection() {
        int minutes = value(0), seconds = value(1), bonus = value(2);
        for (Preset preset : Preset.values()) {
            MaterialButton choice = buttons[preset.ordinal()];
            boolean selected = (same == null || same.isChecked()) && seconds == 0 && minutes == preset.minutes && bonus == preset.bonus;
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

    private TextView heading(LinearLayout page, String title) {
        TextView text = label(title, 13, MUTED);
        text.setLetterSpacing(.14f);
        text.setPadding(0, dp(16), 0, dp(10));
        page.addView(text);
        return text;
    }

    private void setTime(int m, int s, int increment) {
        int[] values = {m, s, increment};
        for (int i = 0; i < fields.length; i++) {
            fields[i].setError(null);
            fields[i].setText(String.valueOf(values[i]));
        }
    }

    private int value(int i) {
        return number(fields[i]);
    }

    private int number(EditText field) {
        String text = field.getText().toString();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    private void prepare() {
        int m = value(0), s = value(1), inc = value(2);
        if (s > 59 || m + s == 0) {
            fields[1].requestFocus();
            fields[1].setError(s > 59 ? "Use 0–59 seconds" : "Choose a positive time");
            return;
        }
        Intent game = new Intent(this, MainTimer.class);
        if (custom) {
            String w = white.getText().toString().trim(), b = black.getText().toString().trim();
            if (w.isEmpty() || b.isEmpty() || w.equalsIgnoreCase(b)) {
                EditText invalid = w.isEmpty() ? white : black;
                invalid.requestFocus();
                invalid.setError("Enter two different player names");
                return;
            }
            if (!same.isChecked()) {
                int bm = number(secondClock[0]), bs = number(secondClock[1]);
                if (bs > 59 || bm + bs == 0) {
                    secondClock[1].requestFocus();
                    secondClock[1].setError(bs > 59 ? "Use 0–59 seconds" : "Choose a positive time");
                    return;
                }
                game.putExtra("blackTime", (60 * bm + bs) * 1000L);
            }
            game.putExtra("white", w).putExtra("black", b).putExtra("save", save.isChecked());
        }
        getSharedPreferences(custom ? "Custom" : "MainActivity", 0).edit().putInt("min", m).putInt("sec", s).putInt("inc", inc).apply();
        startActivity(game
                .putExtra("time", (60 * m + s) * 1000L).putExtra("increment", inc * 1000L));
    }
}
