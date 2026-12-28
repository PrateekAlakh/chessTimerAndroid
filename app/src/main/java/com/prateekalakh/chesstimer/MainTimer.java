package com.prateekalakh.chesstimer;

import android.os.Bundle;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.HapticFeedbackConstants;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.widget.TextViewCompat;
import com.google.android.material.button.MaterialButton;
import static com.prateekalakh.chesstimer.ChessClock.Phase.*;

public class MainTimer extends ClockScreen {
    private ChessClock clock;
    private ToneGenerator tone;
    private boolean vibrate, sound;
    private final LinearLayout[] faces = new LinearLayout[2];
    private final TextView[] times = new TextView[2], labels = new TextView[2];
    private MaterialButton play;
    private LinearLayout page;
    private final Runnable tick = this::render;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        clock = state == null ? fresh() : androidx.core.os.BundleCompat.getSerializable(state, "clock", ChessClock.class);
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { leave(); }
        });
        page = box(false);
        share(page, face(1));
        LinearLayout bar = box(true);
        share(bar, button("Setup", false, v -> leave()));
        play = button("Start", true, v -> {
            long now = SystemClock.elapsedRealtime();
            if (clock.phase() == RUNNING) clock.pause(now);
            else if (clock.phase() == FINISHED) clock = fresh();
            else clock.start(now);
            render();
        });
        share(bar, play);
        share(bar, button("Reset", false, v -> confirm(true)));
        page.addView(bar, -1, dp(68));
        share(page, face(0));
        show(page);
    }

    private ChessClock fresh() {
        return new ChessClock(getIntent().getLongExtra("time", 600000),
                getIntent().getLongExtra("increment", 0));
    }

    private View face(int side) {
        LinearLayout face = faces[side] = box(false);
        if (side == 1) face.setRotation(180);
        face.setPadding(dp(12), dp(8), dp(12), dp(8));
        labels[side] = label("", 16, PAPER);
        times[side] = new AppCompatTextView(this);
        times[side].setGravity(android.view.Gravity.CENTER);
        times[side].setMaxLines(1);
        times[side].setFontFeatureSettings("tnum");
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(times[side], 16, 160, 2,
                TypedValue.COMPLEX_UNIT_SP);
        face.addView(labels[side]);
        share(face, times[side]);
        face.setOnClickListener(v -> {
            if (clock.press(side, SystemClock.elapsedRealtime()) && vibrate) {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
            render();
        });
        return face;
    }

    private void render() {
        page.removeCallbacks(tick);
        long now = SystemClock.elapsedRealtime();
        clock.update(now);
        if (clock.takeTimeout() && sound) {
            try {
                if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 65);
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 400);
            } catch (RuntimeException unavailable) {
                android.util.Log.w("ChessTimer", "Timeout audio unavailable", unavailable);
            }
        }
        boolean running = clock.phase() == RUNNING;
        page.setKeepScreenOn(running);
        play.setText(running ? "Pause" : clock.phase() == READY ? "Start" :
                clock.phase() == PAUSED ? "Resume" : "Rematch");
        for (int i = 0; i < 2; i++) {
            boolean active = i == clock.active();
            long left = clock.remaining(i, now);
            boolean finished = clock.phase() == FINISHED;
            boolean lit = running && active;
            int bg = finished ? (active ? CORAL : MINT) :
                    lit ? (left <= 10000 ? CORAL : MINT) : PANEL;
            int fg = bg == PANEL ? PAPER : INK;
            faces[i].setBackgroundColor(bg);
            faces[i].setClickable(lit);
            String status = finished ? (active ? "Time out" : "Winner") :
                    clock.phase() == READY ? (active ? "Starts first" : "Ready") :
                    clock.phase() == PAUSED ? (active ? "Paused • to move" : "Paused") :
                    active ? "To move" : "Waiting";
            labels[i].setText((i == 0 ? "White" : "Black") + "   ·   " + status
                    + "   ·   Moves " + clock.moves(i));
            labels[i].setTextColor(fg);
            times[i].setTextColor(fg);
            long seconds = (left + 999) / 1000;
            String display = seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
            if (left > 0 && left < 10000) {
                long tenths = (left + 99) / 100;
                display = tenths / 10 + "." + tenths % 10;
            }
            if (!display.contentEquals(times[i].getText())) times[i].setText(display);
        }
        if (running) page.postDelayed(tick, 50);
    }

    private void leave() {
        if (clock.phase() == READY || clock.phase() == FINISHED) finish();
        else confirm(false);
    }

    private void confirm(boolean reset) {
        clock.pause(SystemClock.elapsedRealtime());
        render();
        new AlertDialog.Builder(this).setTitle(reset ? "Reset both clocks?" : "Leave this game?")
                .setMessage("Current times and move counts will be lost.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(reset ? "Reset" : "Leave", (dialog, which) -> {
                    if (reset) { clock = fresh(); render(); }
                    else finish();
                }).show();
    }


    @Override protected void onStart() {
        super.onStart();
        vibrate = feedback().getBoolean(HAPTICS, true);
        sound = feedback().getBoolean(SOUND, true);
        render();
    }

    @Override protected void onDestroy() {
        if (tone != null) tone.release();
        super.onDestroy();
    }
    @Override protected void onStop() { page.removeCallbacks(tick); super.onStop(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putSerializable("clock", clock);
        super.onSaveInstanceState(state);
    }
}
