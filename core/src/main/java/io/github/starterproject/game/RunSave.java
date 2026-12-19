package io.github.starterproject.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import io.github.starterproject.cards.*;
import io.github.starterproject.map.*;

import java.util.ArrayList;
import java.util.List;

/** Serializable snapshot of an in-progress run, plus helpers to read/write it on disk. */
public class RunSave {
    private static final String SAVE_PATH = ".sleigh-the-spire/run.json";

    public static class NodeSave {
        public String type;
        public String entity;
        public boolean visited;
    }

    /** Seed code and history id of the run, so the run can keep its seed and history after loading. */
    public String seed;
    public String runId;
    /** How many history events existed when this snapshot was taken; later ones are discarded on load. */
    public int eventCount;

    public String character;
    public int currentHP;
    public int maxHP;
    public int currentEvade;
    public int gold;
    public int velocity;

    public int floor;
    public int potionSlots;
    public int ascension;

    public int levelNumber;
    public List<NodeSave> nodes = new ArrayList<>();
    public List<String> deck = new ArrayList<>();

    public static RunSave capture(TheGameClass game) {
        RunSave save = new RunSave();
        save.seed = game.runRandom.code();
        if (game.runRecord != null) {
            save.runId = game.runRecord.id;
            save.eventCount = game.runRecord.events.size();
        }
        Player player = game.player;
        save.character = player.character.name();
        save.currentHP = player.currentHP;
        save.maxHP = player.maxHP;
        save.currentEvade = player.currentEvade;
        save.gold = player.gold;
        save.velocity = player.getVelocity();

        save.floor = game.runInfo.floor;
        save.potionSlots = game.runInfo.potionSlots;
        save.ascension = game.runInfo.ascension;

        save.levelNumber = game.level.number;
        for (MapNode node : game.level.nodes) {
            NodeSave nodeSave = new NodeSave();
            nodeSave.type = node.getNodeType().name();
            nodeSave.entity = entityName(node);
            nodeSave.visited = node.visited;
            save.nodes.add(nodeSave);
        }

        for (Card card : game.deck.getCards()) {
            save.deck.add(card.getName()); // generated cards share one class, so the name is what identifies them
        }
        return save;
    }

    public void apply(TheGameClass game) {
        game.runRandom = seed != null ? RunRandom.fromCode(seed) : RunRandom.fresh();
        game.runRecord = RunHistory.find(runId);
        if (game.runRecord != null) {
            // Anything that happened after this snapshot is replayed, so drop it from the history.
            java.util.List<RunRecord.Event> events = game.runRecord.events;
            while (events.size() > eventCount) events.remove(events.size() - 1);
            game.runRecord.outcome = RunRecord.IN_PROGRESS;
            game.runRecord.endedAt = 0;
            RunHistory.flush();
        }
        Player player = game.player;
        player.character = Player.Character.valueOf(character);
        player.currentHP = currentHP;
        player.maxHP = maxHP;
        player.currentEvade = currentEvade;
        player.gold = gold;
        player.setVelocity(Math.max(1, velocity));

        game.runInfo.floor = floor;
        game.runInfo.potionSlots = potionSlots;
        game.runInfo.ascension = ascension;

        game.level.number = levelNumber;
        game.level.nodes.clear();
        for (NodeSave nodeSave : nodes) {
            MapNode node = createNode(nodeSave);
            node.visited = nodeSave.visited;
            game.level.nodes.add(node);
        }

        game.deck.getCards().clear();
        for (String cardName : deck) {
            Card card = createCard(cardName);
            if (card != null) {
                game.deck.addCard(card);
            } else {
                // Saves from older versions can name cards that no longer exist; skip them instead of failing to load.
                Gdx.app.error("RunSave", "Skipping unknown saved card: " + cardName);
            }
        }
        if (game.deck.getCards().isEmpty()) {
            game.deck.reset();
        }
    }

    private static String entityName(MapNode node) {
        if (node instanceof Enemy) return ((Enemy) node).entity.name();
        if (node instanceof Elite) return ((Elite) node).entity.name();
        if (node instanceof Boss) return ((Boss) node).entity.name();
        if (node instanceof Ancient) return ((Ancient) node).entity.name();
        return null;
    }

    private static MapNode createNode(NodeSave s) {
        switch (MapNodeType.valueOf(s.type)) {
            case ENEMY: {
                Enemy n = new Enemy();
                n.entity = Enemy.EnemyEntity.valueOf(s.entity);
                return n;
            }
            case ELITE: {
                Elite n = new Elite();
                n.entity = Elite.EliteEntity.valueOf(s.entity);
                return n;
            }
            case BOSS: {
                Boss n = new Boss();
                n.entity = Boss.BossEntity.valueOf(s.entity);
                return n;
            }
            case ANCIENT: {
                Ancient n = new Ancient();
                n.entity = Ancient.AncientEntity.valueOf(s.entity);
                return n;
            }
            case TREASURE: return new Treasure();
            case MERCHANT: return new Merchant();
            case CAMPFIRE: return new Campfire();
            default: throw new IllegalArgumentException("Unsupported saved node type: " + s.type);
        }
    }

    private static Card createCard(String name) {
        switch (name) {
            case "Dynamite": return new Dynamite();
            case "Defend": return new Defend();
            case "Quickstep": return new Quickstep();
            case "Search": return new Search();
            case "Shelter": return new Shelter();
            case "Skewer": return new Skewer();
            case "Strike": return new Strike();
            default: return StatCards.create(name); // null if unknown
        }
    }

    private static FileHandle file() {
        return Gdx.files.external(SAVE_PATH);
    }

    public static boolean exists() {
        return file().exists();
    }

    public void write() {
        Json json = new Json();
        json.setIgnoreUnknownFields(true);
        file().writeString(json.prettyPrint(this), false, "UTF-8");
    }

    /** Returns the saved run, or null if there is none or it can't be read. */
    public static RunSave read() {
        try {
            FileHandle file = file();
            if (!file.exists()) return null;
            Json json = new Json();
            json.setIgnoreUnknownFields(true);
            return json.fromJson(RunSave.class, file.readString("UTF-8"));
        } catch (Exception e) {
            Gdx.app.error("RunSave", "Could not read saved run", e);
            return null;
        }
    }

    public static void delete() {
        FileHandle file = file();
        if (file.exists()) file.delete();
    }
}
