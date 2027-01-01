package com.prateekalakh.chesstimer;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.Locale;

@Entity(tableName = "games")
public class GameRecord {
    @PrimaryKey @NonNull public String id = "";
    public String white, black;
    public long endedAt, whiteStart, blackStart, increment, whiteLeft, blackLeft, duration;
    public int whiteMoves, blackMoves;
    public ChessClock.Result result;
    public ChessClock.Reason reason;

    static GameRecord completed(ChessClock game, String white, String black, boolean save, long now) {
        if (!save || white == null || black == null || game.phase() != ChessClock.Phase.FINISHED)
            return null;
        GameRecord row = new GameRecord();
        row.id = game.id;
        row.white = white;
        row.black = black;
        row.endedAt = now;
        row.whiteStart = game.initial(0);
        row.blackStart = game.initial(1);
        row.increment = game.increment();
        row.whiteLeft = game.remaining(0, 0);
        row.blackLeft = game.remaining(1, 0);
        row.whiteMoves = game.moves(0);
        row.blackMoves = game.moves(1);
        row.duration = row.whiteStart + row.blackStart + (row.whiteMoves + row.blackMoves)
                * row.increment - row.whiteLeft - row.blackLeft;
        row.result = game.result();
        row.reason = game.reason();
        return row;
    }

    String outcome() {
        return switch (result) {
            case WHITE_WIN -> white + " won";
            case BLACK_WIN -> black + " won";
            case DRAW -> "Draw";
        };
    }

    String cause() {
        return switch (reason) {
            case CHECKMATE -> "Checkmate";
            case RESIGNATION -> "Resignation";
            case TIMEOUT -> "Time out";
            case AGREEMENT -> "Agreement";
            case STALEMATE -> "Stalemate";
            case OTHER -> "";
        };
    }

    static String time(long ms) {
        long seconds = (ms + 999) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    static String elapsed(long ms) {
        long tenths = (ms + 50) / 100;
        return String.format(Locale.ROOT, "%d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10);
    }

    static String moves(int count) {
        return count == 1 ? "1 move" : count + " moves";
    }

    String control() {
        String clocks = time(whiteStart);
        if (whiteStart != blackStart) clocks += " / " + time(blackStart);
        String format = "Custom";
        if (whiteStart == blackStart) {
            long projected = whiteStart + 60 * increment;
            format = projected < 180000 ? "Bullet" : projected < 600000 ? "Blitz"
                    : projected <= 3600000 ? "Rapid" : "Classical";
        }
        return format + "  " + clocks + " + " + increment / 1000 + "s";
    }
}
