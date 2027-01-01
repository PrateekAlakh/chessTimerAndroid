package com.prateekalakh.chesstimer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.room.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

@Database(entities = GameRecord.class, version = 1, exportSchema = false)
public abstract class HistoryStore extends RoomDatabase {
    @Dao
    public interface Games {
        @Insert(onConflict = OnConflictStrategy.IGNORE) void save(GameRecord record);
        @Query("SELECT * FROM games ORDER BY endedAt DESC") List<GameRecord> all();
        @Query("SELECT white AS name FROM games UNION SELECT black FROM games ORDER BY name")
        List<String> names();
        @Delete void remove(GameRecord record);
        @Query("DELETE FROM games") void clear();
    }

    abstract Games games();
    private static HistoryStore instance;
    private static final ExecutorService QUEUE = Executors.newSingleThreadExecutor();

    static void run(Context context, Consumer<Games> operation) {
        Context app = context.getApplicationContext();
        QUEUE.execute(() -> {
            try {
                if (instance == null) {
                    instance = Room.databaseBuilder(app, HistoryStore.class, "matches.db").build();
                }
                operation.accept(instance.games());
            } catch (RuntimeException e) {
                android.util.Log.e("ChessTimer", "History operation failed", e);
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(app,
                        "Could not read or save game history", Toast.LENGTH_LONG).show());
            }
        });
    }
}
