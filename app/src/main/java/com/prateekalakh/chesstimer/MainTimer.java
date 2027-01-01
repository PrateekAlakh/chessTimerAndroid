package com.prateekalakh.chesstimer;

import android.os.Bundle;
import android.widget.ScrollView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.prateekalakh.chesstimer.ChessClock.Result;
import com.prateekalakh.chesstimer.ChessClock.Reason;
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
    private String savedId;
    private String white, black;
    private ToneGenerator tone;
    private boolean vibrate, sound;
    private final LinearLayout[] faces = new LinearLayout[2];
    private final TextView[] times = new TextView[2], labels = new TextView[2];
    private MaterialButton play, action;
    private BottomSheetDialog sheet;
    private LinearLayout page;
    private final Runnable tick = this::render;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        clock = state == null ? fresh() : androidx.core.os.BundleCompat.getSerializable(state, "clock", ChessClock.class);
        white = getIntent().getStringExtra("white");
        black = getIntent().getStringExtra("black");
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
            else if (clock.phase() == FINISHED) clock = clock.rematch();
            else clock.start(now);
            render();
        });
        share(bar, play);
        action = button("Reset", false, v -> {
            if (clock.phase() == PAUSED) showResults();
            else confirm(true);
        });
        share(bar, action);
        page.addView(bar, -1, dp(68));
        share(page, face(0));
        show(page);
    }

    private ChessClock fresh() {
        long base = getIntent().getLongExtra("time", 600000);
        return new ChessClock(base, getIntent().getLongExtra("blackTime", base),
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
        if (clock.phase() == FINISHED && !clock.id.equals(savedId)) {
            savedId = clock.id;
            GameRecord record = GameRecord.completed(clock, white, black,
                    getIntent().getBooleanExtra("save", false), System.currentTimeMillis());
            if (record != null) HistoryStore.run(this, db -> db.save(record));
        }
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
        action.setVisibility(clock.phase() == FINISHED ? View.GONE : View.VISIBLE);
        action.setText(clock.phase() == PAUSED ? "End game" : "Reset");
        for (int i = 0; i < 2; i++) {
            boolean active = i == clock.active();
            long left = clock.remaining(i, now);
            boolean finished = clock.phase() == FINISHED;
            boolean lit = running && active;
            boolean winner = clock.result() == (i == 0 ? Result.WHITE_WIN : Result.BLACK_WIN);
            int bg = finished ? (clock.result() == Result.DRAW ? 0xffbfd6ef : winner ? MINT : CORAL) :
                    lit ? (left <= 10000 ? CORAL : MINT) : PANEL;
            int fg = bg == PANEL ? PAPER : INK;
            faces[i].setBackgroundColor(bg);
            faces[i].setClickable(lit);
            String status = finished ? resultLabel(winner) :
                    clock.phase() == READY ? (active ? "Starts first" : "Ready") :
                    clock.phase() == PAUSED ? (active ? "Paused • to move" : "Paused") :
                    active ? "To move" : "Waiting";
            labels[i].setText(player(i) + "   ·   " + status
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

    private String resultLabel(boolean winner) {
        String outcome = clock.result() == Result.DRAW ? "Draw" : winner ? "Winner" : "Loss";
        switch (clock.reason()) {
            case TIMEOUT: return outcome + " • Time";
            case CHECKMATE: return outcome + " • Checkmate";
            case RESIGNATION: return outcome + " • Resignation";
            case STALEMATE: return "Draw • Stalemate";
            case AGREEMENT: return "Draw • Agreement";
            default: return outcome;
        }
    }

    private void showResults() {
        sheet = new BottomSheetDialog(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout choices = box(false);
        choices.setBackgroundColor(INK);
        choices.setPadding(dp(20), dp(22), dp(20), dp(36));
        scroll.addView(choices);
        sheet.setContentView(scroll);
        showChoices(choices, null);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private String player(int side) {
        String colour = side == 0 ? "White" : "Black";
        String name = side == 0 ? white : black;
        return name == null ? colour : name + " (" + colour + ")";
    }

    private String title(Result result) {
        if (result == Result.WHITE_WIN) return player(0) + " wins";
        if (result == Result.BLACK_WIN) return player(1) + " wins";
        return "Draw";
    }

    private void showChoices(LinearLayout choices, Result selected) {
        choices.removeAllViews();
        choices.addView(label(selected == null ? "End game" : title(selected), 26, PAPER));
        TextView hint = label(selected == null ? "Choose the result" : "Confirm the result with a reason or skip it", 15, MUTED);
        hint.setPadding(0, dp(6), 0, dp(16));
        choices.addView(hint);
        if (selected == null) {
            for (Result result : Result.values()) {
                MaterialButton pick = button(title(result), false, v -> showChoices(choices, result));
                pick.setMinHeight(dp(60));
                choices.addView(pick, -1, -2);
            }
            MaterialButton abandon = button("Abandon game", false, v -> {
                sheet.dismiss();
                confirm(false);
            });
            abandon.setTextColor(CORAL);
            choices.addView(abandon, -1, dp(60));
        } else {
            if (selected == Result.DRAW) {
                reasonButton(choices, selected, Reason.AGREEMENT, "Draw by agreement");
                reasonButton(choices, selected, Reason.STALEMATE, "Stalemate");
            } else {
                reasonButton(choices, selected, Reason.CHECKMATE, "Checkmate");
                reasonButton(choices, selected, Reason.RESIGNATION, "Resignation");
            }
            reasonButton(choices, selected, Reason.OTHER, "Confirm without reason");
            choices.addView(button("Change result", false, v -> showChoices(choices, null)), -1, dp(60));
        }
        choices.addView(button("Cancel", true, v -> sheet.dismiss()), -1, dp(60));
    }

    private void reasonButton(LinearLayout choices, Result result, Reason reason, String text) {
        choices.addView(button(text, false, v -> {
            clock.end(result, reason);
            sheet.dismiss();
            render();
        }), -1, dp(60));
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
        if (sheet != null) sheet.dismiss();
        if (tone != null) tone.release();
        super.onDestroy();
    }
    @Override protected void onStop() { page.removeCallbacks(tick); super.onStop(); }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putSerializable("clock", clock);
        super.onSaveInstanceState(state);
    }
}
