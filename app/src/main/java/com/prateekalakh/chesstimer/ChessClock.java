package com.prateekalakh.chesstimer;

import java.io.Serializable;

/** All timestamps use elapsedRealtime milliseconds. Only the active balance is live. */
final class ChessClock implements Serializable {
    private static final long serialVersionUID = 1L;
    enum Phase { READY, RUNNING, PAUSED, FINISHED }
    enum Result { WHITE_WIN, BLACK_WIN, DRAW }
    enum Reason { CHECKMATE, RESIGNATION, STALEMATE, AGREEMENT, TIMEOUT, OTHER }

    private Result result;
    private Reason reason;
    final String id = java.util.UUID.randomUUID().toString();
    private final long[] initial;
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
        this(initial, initial, increment);
    }

    ChessClock(long white, long black, long increment) {
        if (white <= 0 || black <= 0 || increment < 0) throw new IllegalArgumentException();
        initial = new long[]{white, black};
        balances = initial.clone();
        this.increment = increment;
    }

    long initial(int side) { return initial[side]; }
    long increment() { return increment; }
    Result result() { return result; }
    Reason reason() { return reason; }
    ChessClock rematch() { return new ChessClock(initial[0], initial[1], increment); }

    void end(Result outcome, Reason cause) {
        if (phase != Phase.PAUSED) return;
        if (outcome == null || cause == null || cause == Reason.TIMEOUT)
            throw new IllegalArgumentException("Invalid manual result");
        boolean drawReason = cause == Reason.STALEMATE || cause == Reason.AGREEMENT;
        if (cause != Reason.OTHER && drawReason != (outcome == Result.DRAW))
            throw new IllegalArgumentException("Reason does not match result");
        result = outcome;
        reason = cause;
        phase = Phase.FINISHED;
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
            result = active == 0 ? Result.BLACK_WIN : Result.WHITE_WIN;
            reason = Reason.TIMEOUT;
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
