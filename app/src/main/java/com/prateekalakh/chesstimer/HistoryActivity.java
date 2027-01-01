package com.prateekalakh.chesstimer;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.button.MaterialButton;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import static com.prateekalakh.chesstimer.GameRecord.elapsed;
import static com.prateekalakh.chesstimer.GameRecord.moves;

public class HistoryActivity extends ClockScreen {
    private LinearLayout rows;
    private MaterialButton clear;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = box(false);
        LinearLayout bar = box(true);
        share(bar, button("Home", false, v -> finish()));
        clear = button("Clear all", false, v -> confirm(null));
        clear.setTextColor(CORAL);
        clear.setVisibility(View.INVISIBLE);
        share(bar, clear);
        page.addView(bar, -1, dp(66));
        page.addView(label("Game history", 30, PAPER));
        page.addView(label("Only on this phone", 14, MUTED));
        ScrollView scroll = new ScrollView(this);
        rows = box(false);
        rows.setPadding(dp(14), dp(12), dp(14), dp(12));
        scroll.addView(rows);
        share(page, scroll);
        show(page);
        HistoryStore.run(this, this::load);
    }

    private void load(HistoryStore.Games db) {
        List<GameRecord> games = db.all();
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            rows.removeAllViews();
            clear.setVisibility(games.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            if (games.isEmpty()) {
                rows.addView(label("\nNo games yet\n", 22, PAPER));
                rows.addView(label("Finish a custom game with saving enabled to see it here.", 16, MUTED));
            }
            for (GameRecord game : games) addGame(game);
        });
    }

    private void addGame(GameRecord g) {
        LinearLayout card = box(false);
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(PANEL);
        background.setCornerRadius(dp(18));
        card.setBackground(background);
        card.setPadding(dp(12), dp(16), dp(12), dp(6));
        String date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(g.endedAt));
        card.addView(label(date, 13, MUTED));
        card.addView(label(g.outcome() + (g.cause().isEmpty() ? "" : " · " + g.cause()), 21, MINT));
        card.addView(label(g.control() + "   ·   Played " + elapsed(g.duration), 15, PAPER));
        LinearLayout sides = box(true);
        share(sides, label("White · " + g.white + "\n" + elapsed(g.whiteLeft) + " left\n"
                + moves(g.whiteMoves), 15, PAPER));
        share(sides, label("Black · " + g.black + "\n" + elapsed(g.blackLeft) + " left\n"
                + moves(g.blackMoves), 15, PAPER));
        card.addView(sides, -1, -2);
        MaterialButton delete = button("Delete game", false, v -> confirm(g));
        delete.setTextColor(CORAL);
        card.addView(delete);
        rows.addView(card, -1, -2);
        rows.addView(new View(this), -1, dp(14));
    }

    private void confirm(GameRecord game) {
        new AlertDialog.Builder(this).setTitle(game == null ? "Clear all game history?" : "Delete this game?")
                .setMessage("This cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> HistoryStore.run(this, db -> {
                    if (game == null) db.clear();
                    else db.remove(game);
                    load(db);
                })).show();
    }
}
