package com.prateekalakh.chesstimer;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.prateekalakh.chesstimer.ChessClock.Phase.*;

public class ChessClockTest {
    private final ChessClock clock = new ChessClock(10000, 0);

    @Test public void onlyCompletedMovesSignalFeedback() {
        assertFalse(clock.press(0, 0));
        clock.start(0);
        assertFalse(clock.press(1, 100));
        assertTrue(clock.press(0, 120));
        assertFalse(clock.press(0, 125));
        assertFalse(clock.takeTimeout());
        assertFalse(clock.press(1, 10120));
        assertTrue(clock.takeTimeout());
        clock.update(11000);
        assertFalse(clock.takeTimeout());
    }

    @Test public void timeoutFromPauseSignalsOnce() {
        clock.start(0);
        clock.pause(10001);
        assertTrue(clock.takeTimeout());
        assertFalse(clock.takeTimeout());
    }

    @Test public void quickTurnsChargeExactElapsedTime() {
        clock.start(0);
        for (int i = 1; i <= 20; i++) clock.press((i - 1) % 2, i * 100);
        assertEquals(9000, clock.remaining(0, 2000));
        assertEquals(9000, clock.remaining(1, 2000));
        assertEquals(10, clock.moves(1));
    }

    @Test public void pauseAndRepeatedResumePreserveFractions() {
        clock.start(0);
        clock.pause(350);
        clock.press(0, 600);
        assertEquals(PAUSED, clock.phase());
        clock.start(1000);
        clock.start(1100);
        assertEquals(9500, clock.remaining(0, 1150));
        assertEquals(0, clock.moves(0));
    }

    @Test public void onlyValidPressAddsIncrement() {
        ChessClock game = new ChessClock(10000, 2000);
        game.press(0, 0);
        game.start(100);
        game.press(1, 200);
        game.press(0, 400);
        game.press(0, 500);
        assertEquals(11700, game.remaining(0, 600));
        assertEquals(9800, game.remaining(1, 600));
        assertEquals(1, game.moves(0));
    }

    @Test public void flagPrecedesIncrementAndCannotRestart() {
        ChessClock game = new ChessClock(500, 2000);
        game.start(100);
        game.press(0, 600);
        game.start(700);
        game.pause(800);
        assertEquals(FINISHED, game.phase());
        assertEquals(0, game.remaining(0, 900));
        assertEquals(0, game.moves(0));
    }

    @Test public void delayedUpdateFlagsCorrectPlayer() {
        clock.start(0);
        clock.press(0, 50);
        clock.update(50000);
        assertEquals(FINISHED, clock.phase());
        assertEquals(1, clock.active());
        assertEquals(9950, clock.remaining(0, 50000));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectZero() { new ChessClock(0, 0); }
}
