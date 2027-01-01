package com.prateekalakh.chesstimer;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.prateekalakh.chesstimer.ChessClock.Reason.*;
import static com.prateekalakh.chesstimer.ChessClock.Result.*;

public class GameRecordTest {
    private final ChessClock clock = new ChessClock(60000, 120000, 2000);

    private GameRecord record() {
        return GameRecord.completed(clock, "Ada", "Sam", true, 123);
    }

    @Test public void historyShowsTenthsAndMoveCounts() {
        assertEquals("0:01.2", GameRecord.elapsed(1200));
        assertEquals("1:00.0", GameRecord.elapsed(59996));
        assertEquals("1 move", GameRecord.moves(1));
        assertEquals("0 moves", GameRecord.moves(0));
    }

    @Test public void unusedAndAbandonedGamesHaveNoRecord() {
        assertNull(record());
        clock.start(0);
        assertNull(record());
        clock.pause(800);
        assertNull(record());
    }

    @Test public void anonymousAndOptedOutGamesStayPrivate() {
        clock.start(0);
        clock.update(60000);
        assertNull(GameRecord.completed(clock, null, null, true, 123));
        assertNull(GameRecord.completed(clock, "Ada", "Sam", false, 123));
    }

    @Test public void durationExcludesPausesAndBonusTime() {
        clock.start(0);
        clock.press(0, 1500);
        clock.pause(2000);
        clock.start(11000);
        clock.pause(12000);
        clock.end(DRAW, AGREEMENT);
        GameRecord g = record();
        assertEquals(3000, g.duration);
        assertEquals(60500, g.whiteLeft);
        assertEquals(118500, g.blackLeft);
        assertEquals(1, g.whiteMoves);
        assertEquals(0, g.blackMoves);
        assertEquals("Draw", g.outcome());
        assertEquals("Agreement", g.cause());
        assertEquals(123, g.endedAt);
        assertEquals("Custom  1:00 / 2:00 + 2s", g.control());
    }

    @Test public void timeoutRecordsWinnerOnceWithStableId() {
        clock.start(0);
        clock.update(90000);
        assertEquals("Sam won", record().outcome());
        assertEquals("Time out", record().cause());
        assertEquals(60000, record().duration);
        assertEquals(record().id, record().id);
    }

    @Test public void rematchPreservesHandicapButHasNewIdentity() {
        clock.start(0);
        clock.update(60000);
        ChessClock next = clock.rematch();
        assertNotEquals(record().id, next.id);
        assertEquals(60000, next.remaining(0, 0));
        assertEquals(120000, next.remaining(1, 0));
        assertEquals(2000, next.increment());
    }
}
