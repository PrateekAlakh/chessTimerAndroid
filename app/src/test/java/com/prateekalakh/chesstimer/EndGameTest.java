package com.prateekalakh.chesstimer;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.prateekalakh.chesstimer.ChessClock.Phase.*;
import static com.prateekalakh.chesstimer.ChessClock.Result.*;
import static com.prateekalakh.chesstimer.ChessClock.Reason.*;

public class EndGameTest {
    private final ChessClock game = new ChessClock(60000, 2000);

    @Test public void manualWinFreezesBothClocksWithoutBeep() {
        game.start(0);
        game.press(0, 3000);
        game.pause(5000);
        game.end(BLACK_WIN, CHECKMATE);
        game.start(6000);
        assertFalse(game.press(1, 7000));
        assertEquals(FINISHED, game.phase());
        assertEquals(BLACK_WIN, game.result());
        assertEquals(CHECKMATE, game.reason());
        assertEquals(59000, game.remaining(0, 100000));
        assertEquals(58000, game.remaining(1, 100000));
        assertFalse(game.takeTimeout());
    }

    @Test public void resultRequiresPauseAndCannotBeReplaced() {
        game.end(WHITE_WIN, OTHER);
        assertNull(game.result());
        game.start(0);
        game.end(WHITE_WIN, RESIGNATION);
        assertEquals(RUNNING, game.phase());
        game.pause(1);
        game.end(DRAW, AGREEMENT);
        game.end(WHITE_WIN, OTHER);
        assertEquals(DRAW, game.result());
        assertEquals(AGREEMENT, game.reason());
    }

    @Test public void timeoutAtPauseWinsRace() {
        game.start(0);
        game.pause(60000);
        game.end(DRAW, OTHER);
        assertEquals(BLACK_WIN, game.result());
        assertEquals(TIMEOUT, game.reason());
        assertTrue(game.takeTimeout());
    }

    @Test public void rematchRestoresIncrementAndWaitsForStart() {
        game.start(0);
        game.press(0, 500);
        game.pause(700);
        game.end(WHITE_WIN, RESIGNATION);
        ChessClock next = game.rematch();
        assertEquals(READY, next.phase());
        assertNull(next.result());
        assertNull(next.reason());
        assertEquals(0, next.active());
        for (int i = 0; i < 2; i++) {
            assertEquals(60000, next.remaining(i, 80000));
            assertEquals(0, next.moves(i));
        }
        next.start(80000);
        next.press(0, 81000);
        assertEquals(61000, next.remaining(0, 81000));
    }

    @Test(expected = IllegalArgumentException.class)
    public void stalemateCannotHaveWinner() {
        game.start(0);
        game.pause(1);
        game.end(WHITE_WIN, STALEMATE);
    }
}
