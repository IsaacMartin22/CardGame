package io.github.starterproject.game;

import java.util.ArrayList;
import java.util.List;

/** One run in the history: its seed, outcome, and every decision made along with the options available. */
public class RunRecord {
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String DEFEAT = "DEFEAT";
    public static final String COMPLETED = "COMPLETED";
    public static final String ABANDONED = "ABANDONED";

    public static class Event {
        public int floor;
        /** MAP, BATTLE, PLAY, REWARD, CARD_REWARD, NODE */
        public String category;
        public String title;
        public List<String> options = new ArrayList<>();
        /** The option that was picked, or null if this entry is informational. */
        public String chosen;
    }

    public String id;
    public String seed;
    public String character;
    public boolean simulated;
    public String outcome = IN_PROGRESS;
    public long startedAt;
    public long endedAt;
    public List<Event> events = new ArrayList<>();

    public int floorReached() {
        int floor = 1;
        for (Event event : events) {
            floor = Math.max(floor, event.floor);
        }
        return floor;
    }
}
