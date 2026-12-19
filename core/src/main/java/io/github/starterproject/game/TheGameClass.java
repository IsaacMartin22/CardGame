package io.github.starterproject.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.actors.CardActor;
import io.github.starterproject.screens.ScreenStack;
import io.github.starterproject.map.Level;
import io.github.starterproject.screens.MainMenuScreen;

public class TheGameClass extends Game {
    private static final String PREFERENCES_NAME = "CardGame";
    private static final String MASTER_VOLUME_KEY = "masterVolume";
    private static final String MUSIC_VOLUME_KEY = "musicVolume";

    public AssetManager assets;
    public Stage stage;
    public Skin skin;
    public io.github.starterproject.ui.UiTheme theme;
    public ScreenStack screenStack;

    public Deck deck;
    public Level level;
    public Player player;
    public RunInfo runInfo;
    public Difficulty difficulty;
    public RunRandom runRandom;
    /** The history entry for the run in progress; null when there is no run. */
    public RunRecord runRecord;
    /** Index in level.nodes of the node currently being played; used to derive per-node random streams. */
    public int currentNodeIndex;
    /** True for the headless instances the simulator creates; they never touch files. */
    public boolean simulated;
    public float masterVolume = 1f;
    public float musicVolume = 0.7f;
    private Preferences preferences;

    public void create() {
        preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        masterVolume = preferences.getFloat(MASTER_VOLUME_KEY, masterVolume);
        musicVolume = preferences.getFloat(MUSIC_VOLUME_KEY, musicVolume);

        this.skin = new Skin(Gdx.files.internal("uiskin.json"));
        this.theme = new io.github.starterproject.ui.UiTheme(skin.getFont("default-font"));
        this.stage = new Stage(new ScreenViewport());
        this.deck = new Deck();
        this.screenStack = new ScreenStack(this);
        this.runRandom = RunRandom.fresh();
        this.level = new Level(runRandom.stream("level", 1));
        this.player = new Player();
        this.runInfo = new RunInfo();
        this.difficulty = new Difficulty();

        loadAssets();
        updateMusicVolume();

        // start with main menu screen
        screenStack.push(new MainMenuScreen(this));
    }

    public void setMasterVolume(float volume) {
        masterVolume = MathUtils.clamp(volume, 0f, 1f);
        preferences.putFloat(MASTER_VOLUME_KEY, masterVolume);
        preferences.flush();
        updateMusicVolume();
    }

    public void setMusicVolume(float volume) {
        musicVolume = MathUtils.clamp(volume, 0f, 1f);
        preferences.putFloat(MUSIC_VOLUME_KEY, musicVolume);
        preferences.flush();
        updateMusicVolume();
    }

    public void playSound(Sound sound, float volume) {
        sound.play(masterVolume * volume);
    }

    private void updateMusicVolume() {
        if (assets == null) {
            return;
        }

        Array<Music> musicTracks = assets.getAll(Music.class, new Array<Music>());
        for (Music music : musicTracks) {
            music.setVolume(masterVolume * musicVolume);
        }
    }

    /** Starts a brand-new run with a fresh seed. Any saved run is erased and recorded as abandoned. */
    public void startNewRun() {
        RunSave previous = RunSave.read();
        if (previous != null) {
            RunHistory.finishIfInProgress(previous.runId, RunRecord.ABANDONED);
        }
        RunSave.delete();
        reset();
        runRecord = RunHistory.begin(runRandom.code(), player.character.name());
    }

    /** Moves to the next act (new map, new random stream). Returns false if the current act is the last. */
    public boolean advanceAct() {
        if (level.number >= Level.MAX_ACTS) {
            return false;
        }
        level.increaseFloor(runRandom.stream("level", level.number + 1));
        runInfo.floor = level.number;
        logEvent("ACT", "Act " + level.number + " begins");
        return true;
    }

    /** Appends a decision (or notable occurrence) to the current run's history. */
    public void logEvent(String category, String title, java.util.List<String> options, String chosen) {
        if (runRecord == null) return;
        RunRecord.Event event = new RunRecord.Event();
        event.floor = level.number;
        event.category = category;
        event.title = title;
        if (options != null) event.options.addAll(options);
        event.chosen = chosen;
        runRecord.events.add(event);
        if (!simulated) RunHistory.flush();
    }

    public void logEvent(String category, String title) {
        logEvent(category, title, null, null);
    }

    /** Marks the current run as finished. Finished runs can no longer be continued. */
    public void endRun(String outcome) {
        if (runRecord != null) {
            runRecord.outcome = outcome;
            runRecord.endedAt = System.currentTimeMillis();
            RunHistory.flush();
        }
        RunSave.delete();
    }

    /** State captured when the current map node was entered; saved instead of live state if the player quits mid-node. */
    public RunSave nodeEntrySnapshot;

    public void saveRun(boolean inNode) {
        RunSave save = (inNode && nodeEntrySnapshot != null) ? nodeEntrySnapshot : RunSave.capture(this);
        save.write();
    }

    /** Loads the saved run into the game state. Returns false if there is no readable save. */
    public boolean loadRun() {
        RunSave save = RunSave.read();
        if (save == null) return false;
        try {
            reset();
            save.apply(this);
            return true;
        } catch (Exception e) {
            Gdx.app.error("RunSave", "Saved run is corrupt", e);
            reset();
            return false;
        }
    }

    public void reset() {
        nodeEntrySnapshot = null;
        runRecord = null;
        runRandom = RunRandom.fresh();
        player.reset();
        deck.reset();
        level.reset(runRandom.stream("level", 1));
        runInfo.reset();
    }

    private void loadAssets() {
        this.assets = new AssetManager();
        loadStatuses();
        loadCards();
        loadSounds();
        loadMusic();
        loadBackgrounds();
        loadNodes();
        loadIcons();
        loadEnemies();
        assets.finishLoading();
    }

    private void loadStatuses() {
        assets.load("status/vulnerable.png", Texture.class);
        assets.load("status/weak.png", Texture.class);
        assets.load("status/wobble.png", Texture.class);
        assets.load("status/slippery.png", Texture.class);
        assets.load("status/rattle.png", Texture.class);
//        assets.load("status/strength.png", Texture.class);
//        assets.load("status/dexterity.png", Texture.class);
//        assets.load("status/poison.png", Texture.class);
    }

    private void loadCards() {
        assets.load("cards/defend.png", Texture.class);
        assets.load("cards/strike.png", Texture.class);
        assets.load("cards/shelter.png", Texture.class);
        assets.load("cards/skewer.png", Texture.class);
        assets.load("cards/search.png", Texture.class);

    }

    private void loadEnemies() {
        assets.load("characters/elf.png", Texture.class);
        assets.load("characters/spider.png", Texture.class);
        assets.load("characters/alien.png", Texture.class);
        assets.load("characters/shark.png", Texture.class);
    }

    private void loadNodes() {
        assets.load("nodes/enemy.png", Texture.class);
        assets.load("nodes/elite.png", Texture.class);
        assets.load("nodes/event.png", Texture.class);
        assets.load("nodes/campfire.png", Texture.class);
        assets.load("nodes/merchant.png", Texture.class);
        assets.load("nodes/boss.png", Texture.class);
        assets.load("nodes/ancient.png", Texture.class);
    }

    private void loadIcons() {
        assets.load("icons/health.png", Texture.class);
        assets.load("icons/gold.png", Texture.class);
    }

    private void loadSounds() {
        assets.load("audio/sfx/squish.mp3", Sound.class);
        assets.load("audio/sfx/blacksmithhammer.mp3", Sound.class);
        assets.load("audio/sfx/drop.mp3", Sound.class);
        assets.load("audio/sfx/crash.ogg", Sound.class);
        assets.load("audio/sfx/explosion.wav", Sound.class);
    }

    private void loadMusic() {
        assets.load("audio/music/battle_music.mp3", Music.class);
        assets.load("audio/music/boss_music.mp3", Music.class);
        assets.load("audio/music/elite_music.mp3", Music.class);
        assets.load("audio/music/ice_music.mp3", Music.class);
    }

    private void loadBackgrounds() {
        assets.load("backgrounds/death.jpg", Texture.class);

        // Png
        assets.load("backgrounds/main_menu.png", Texture.class);
        assets.load("backgrounds/ice_tunnels.png", Texture.class);
        assets.load("backgrounds/snowscape.png", Texture.class);
        assets.load("backgrounds/map.jpg", Texture.class);
        assets.load("backgrounds/campfire_background.png", Texture.class);
        assets.load("backgrounds/merchant_background.png", Texture.class);
        assets.load("backgrounds/treasure_chest.png", Texture.class);
        assets.load("backgrounds/ancient_background.png", Texture.class);

        assets.load("backgrounds/autumn_orange_background.png", Texture.class);
        assets.load("backgrounds/autumn_red_background.png", Texture.class);
        assets.load("backgrounds/canyon_background.png", Texture.class);
        assets.load("backgrounds/colliseum_background.png", Texture.class);
        assets.load("backgrounds/desert_background.png", Texture.class);
        assets.load("backgrounds/dungeon_background.png", Texture.class);
        assets.load("backgrounds/forest_background.png", Texture.class);
        assets.load("backgrounds/plains_background.png", Texture.class);
        assets.load("backgrounds/snow_background.png", Texture.class);
    }

    @Override
    public void render() {
        super.render(); // delegates to current screen
    }

    @Override
    public void dispose() {
        super.dispose();
        if (stage != null) stage.dispose();
        if (theme != null) theme.dispose();
        if (skin != null) skin.dispose();
        if (assets != null) assets.dispose();
        CardActor.disposeTemplates();
    }

}
