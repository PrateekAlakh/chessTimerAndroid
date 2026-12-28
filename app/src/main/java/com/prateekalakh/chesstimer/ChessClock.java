package com.prateekalakh.chesstimer;

import java.io.Serializable;

/** All timestamps use elapsedRealtime milliseconds. Only the active balance is live. */
final class ChessClock implements Serializable {
    private static final long serialVersionUID = 1L;
    enum Phase { READY, RUNNING, PAUSED, FINISHED }
    private final long[] balances;
    private final int[] moves = new int[2];
    private final long increment;
    private long started;
    private boolean timeoutPending;

    boolean takeTimeout() {
        boolean pending = timeoutPending;
        timeoutPending = false;
        return pending;
    }
    private int active;
    private Phase phase = Phase.READY;

    ChessClock(long initial, long increment) {
        if (initial <= 0 || increment < 0) throw new IllegalArgumentException();
        balances = new long[]{initial, initial};
        this.increment = increment;
    }

    Phase phase() { return phase; }
    int active() { return active; }
    int moves(int side) { return moves[side]; }

    long remaining(int side, long now) {
        long elapsed = phase == Phase.RUNNING && side == active ? now - started : 0;
        return Math.max(0, balances[side] - elapsed);
    }

    void update(long now) {
        if (phase == Phase.RUNNING && remaining(active, now) == 0) {
            balances[active] = 0;
            phase = Phase.FINISHED;
            timeoutPending = true;
        }
    }

    void start(long now) {
        if (phase != Phase.READY && phase != Phase.PAUSED) return;
        started = now;
        phase = Phase.RUNNING;
    }

    void pause(long now) {
        update(now);
        if (phase != Phase.RUNNING) return;
        balances[active] = remaining(active, now);
        phase = Phase.PAUSED;
    }

    boolean press(int side, long now) {
        update(now);
        if (phase != Phase.RUNNING || side != active) return false;
        balances[active] = remaining(active, now) + increment;
        moves[active]++;
        active = 1 - active;
        started = now;
        return true;
    }
}
