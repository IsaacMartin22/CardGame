package io.github.starterproject.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Persistent list of past and current runs (oldest first), stored next to the run save. */
public class RunHistory {
    private static final String PATH = ".sleigh-the-spire/history.json";
    private static final int MAX_RUNS = 200;

    public static class File {
        public List<RunRecord> runs = new ArrayList<>();
    }

    private static List<RunRecord> runs;

    private static FileHandle file() {
        return Gdx.files.external(PATH);
    }

    private static List<RunRecord> runs() {
        if (runs == null) {
            runs = new ArrayList<>();
            try {
                FileHandle file = file();
                if (file.exists()) {
                    Json json = new Json();
                    json.setIgnoreUnknownFields(true);
                    File loaded = json.fromJson(File.class, file.readString("UTF-8"));
                    if (loaded != null && loaded.runs != null) runs.addAll(loaded.runs);
                }
            } catch (Exception e) {
                Gdx.app.error("RunHistory", "Could not read run history", e);
            }
        }
        return runs;
    }

    /** All runs, oldest first. */
    public static List<RunRecord> all() {
        return new ArrayList<>(runs());
    }

    public static RunRecord begin(String seed, String character) {
        RunRecord record = new RunRecord();
        record.id = UUID.randomUUID().toString();
        record.seed = seed;
        record.character = character;
        record.startedAt = System.currentTimeMillis();
        runs().add(record);
        while (runs().size() > MAX_RUNS) runs().remove(0);
        flush();
        return record;
    }

    public static RunRecord find(String id) {
        if (id == null) return null;
        for (RunRecord record : runs()) {
            if (id.equals(record.id)) return record;
        }
        return null;
    }

    /** Marks a run that is still in progress as finished with the given outcome. */
    public static void finishIfInProgress(String id, String outcome) {
        RunRecord record = find(id);
        if (record != null && RunRecord.IN_PROGRESS.equals(record.outcome)) {
            record.outcome = outcome;
            record.endedAt = System.currentTimeMillis();
            flush();
        }
    }

    public static void flush() {
        try {
            File out = new File();
            out.runs = runs();
            Json json = new Json();
            file().writeString(json.prettyPrint(out), false, "UTF-8");
        } catch (Exception e) {
            Gdx.app.error("RunHistory", "Could not write run history", e);
        }
    }
}
