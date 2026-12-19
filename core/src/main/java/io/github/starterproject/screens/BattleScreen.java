package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.DistanceFieldFont;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.actions.CardFlickAction;
import io.github.starterproject.actions.PlayerExitAction;
import io.github.starterproject.actions.ScreenShakeAction;
import io.github.starterproject.actors.CardActor;
import io.github.starterproject.actors.EnemyActor;
import io.github.starterproject.actors.HandActor;
import io.github.starterproject.actors.PlayerActor;
import io.github.starterproject.cards.Card;
import io.github.starterproject.cards.CardType;
import io.github.starterproject.cards.Defend;
import io.github.starterproject.cards.Shelter;
import io.github.starterproject.game.Battle;
import io.github.starterproject.game.BattleEnemy;
import io.github.starterproject.game.Hand;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.game.status.Status;
import io.github.starterproject.game.status.Vulnerable;
import io.github.starterproject.game.status.Weak;
import io.github.starterproject.game.status.Wobble;
import io.github.starterproject.game.status.Slippery;
import io.github.starterproject.game.status.Rattle;
import io.github.starterproject.map.Enemy;
import io.github.starterproject.game.RunRecord;
import io.github.starterproject.map.MapNodeType;
import io.github.starterproject.overlays.DebugOverlay;
import io.github.starterproject.overlays.RunInfoOverlay;
import java.util.ArrayList;
import java.util.List;

public class BattleScreen implements Screen {
    private static final float ATTACK_SOUND_VOLUME = 0.5f;
    private static final float PLAYED_CARD_FLICK_DURATION = 0.2f;
    private static final String[] REGULAR_ENEMY_BACKGROUNDS = {
        "backgrounds/autumn_orange_background.png",
        "backgrounds/autumn_red_background.png",
        "backgrounds/canyon_background.png",
        "backgrounds/colliseum_background.png",
        "backgrounds/desert_background.png",
        "backgrounds/dungeon_background.png",
        "backgrounds/forest_background.png",
        "backgrounds/plains_background.png",
        "backgrounds/snow_background.png"
    };

    final TheGameClass game;
    final DebugOverlay debugOverlay;
    final RunInfoOverlay runInfoOverlay;
    final Battle battle;

    private Stage stage;
    private HandActor handActor;
    private EnemyActor enemyActor;
    private PlayerActor playerActor;
    private Table enemyStatusTable;
    private Table playerStatusTable;
    private Table enemyNameTable;
    private boolean enemyDefeatFadeStarted;
    private boolean playingCardAnimation;
    private boolean leavingBattle;
    private boolean playerExitFinished;

    private final Music battleMusic;
    private final Music eliteMusic;
    private final Music bossMusic;
    private final DistanceFieldFont titleFont;
    private final ShaderProgram titleShader;
    private Sound evadeGainSound;
    private Sound attackSound;
    private Sound squishSound;
    private MapNodeType type;

    public BattleScreen(final TheGameClass game, MapNodeType type) {
        this.game = game;
        this.type = type;
        this.stage = new Stage(new ScreenViewport());
        this.battle = new Battle(game, BattleEnemy.forAct(game.level.number));
        this.battle.initializePiles(game.deck);
        game.logEvent("BATTLE", "Battle started (" + type + ")");
        int initialDrawCount = this.battle.drawCards(Hand.HAND_LIMIT);

        String backgroundFilename = REGULAR_ENEMY_BACKGROUNDS[0];
        switch (type) {
            case BOSS:
                backgroundFilename = "backgrounds/colliseum_background.png";
                break;
            case ELITE:
                backgroundFilename = "backgrounds/desert_background.png";
                break;
            case ENEMY:
                backgroundFilename = getRandomEnemyBackground();
                break;
        }

        Image backgroundImage = new Image(game.assets.get(backgroundFilename, Texture.class));
        backgroundImage.setFillParent(true);


        this.evadeGainSound = game.assets.get("audio/sfx/blacksmithhammer.mp3", Sound.class);
        this.attackSound = game.assets.get("audio/sfx/crash.ogg", Sound.class);
        this.squishSound = game.assets.get("audio/sfx/squish.mp3", Sound.class);

        enemyActor = new EnemyActor(game.skin, game.assets.get("characters/spider.png", Texture.class));
        enemyActor.setTouchable(Touchable.enabled);
        enemyActor.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (handActor.isSelectedCardRequiresTarget()) {
                    playSelectedCard();
                }
            }
        });

        playerActor = new PlayerActor(game.skin, game.assets.get("characters/elf.png", Texture.class));

        TextButton endTurn = new TextButton("End Turn", game.theme.accentButton);

        Table rootTable = new Table();
        rootTable.setFillParent(true);
        rootTable.add().expand().fill();
        rootTable.row();

        handActor = new HandActor(game.skin, game.assets);
        handActor.setPlayRequestHandler(this::playSelectedCard);
        handActor.setTargetHitTester(this::isPointerOverEnemy);

        rootTable.row();
        rootTable.add(handActor).expandX().fillX().height(220f).bottom().center().padBottom(2f);

        Table endTurnTable = new Table();
        endTurnTable.setFillParent(true);
        endTurnTable.bottom().right();
        endTurnTable.add(endTurn).width(200).height(100).pad(0f, 32f, 32f, 32f);

        enemyStatusTable = new Table();
        playerStatusTable = new Table();

        refreshHandView(initialDrawCount);

        // background should be behind the UI table
        stage.addActor(backgroundImage);
        stage.addActor(enemyActor);
        stage.addActor(playerActor);
        stage.addActor(enemyStatusTable);
        stage.addActor(playerStatusTable);
        stage.addActor(rootTable);
        stage.addActor(endTurnTable);

        this.debugOverlay = new DebugOverlay(stage, game.skin, game);
        this.runInfoOverlay = new RunInfoOverlay(game);
        stage.addActor(runInfoOverlay);

        titleFont = new DistanceFieldFont(Gdx.files.internal("fonts/spire-header.fnt"));
        titleFont.setDistanceFieldSmoothing(8f);
        titleShader = DistanceFieldFont.createDistanceFieldShader();
        Label.LabelStyle enemyNameStyle = new Label.LabelStyle(game.skin.get(Label.LabelStyle.class));
        enemyNameStyle.font = titleFont;
        Label enemyName = new Label("SPIDER", enemyNameStyle) {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                ShaderProgram previousShader = batch.getShader();
                batch.setShader(titleShader);
                try {
                    super.draw(batch, parentAlpha);
                }
                finally {
                    batch.setShader(previousShader);
                }
            }
        };
        enemyName.setFontScale(1.2f);
        enemyNameTable = new Table();
        enemyNameTable.setFillParent(true);
        enemyNameTable.setTouchable(Touchable.disabled);
        enemyNameTable.top().padTop(runInfoOverlay.getHeight() + 24f);
        enemyNameTable.add(enemyName);
        enemyNameTable.getColor().a = 0f;
        enemyNameTable.addAction(Actions.sequence(
            Actions.fadeIn(0.5f),
            Actions.delay(2f),
            Actions.fadeOut(0.5f),
            Actions.removeActor()
        ));
        stage.addActor(enemyNameTable);

        endTurn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (playingCardAnimation) {
                    return;
                }
                playingCardAnimation = true;
                logPlay("End turn");
                enemyActor.ramPlayer(playerActor.getX(), () -> {
                    int damageTaken = battle.endPlayerTurn();
                    playerActor.showDamage(damageTaken);
                    refreshHandView(0);
                    if (damageTaken > 0) {
                        shakeScreen();
                    }
                }, () -> {
                    playingCardAnimation = false;
                    if (battle.getBattleResult() == Battle.BattleResult.DEFEAT) {
                        recordBattleOutcome(battle.getBattleResult());
                        game.screenStack.push(new DeathScreen(game));
                    }
                    else if (battle.getBattleResult() == Battle.BattleResult.VICTORY) {
                        recordBattleOutcome(battle.getBattleResult());
                        game.screenStack.push(new VictoryScreen(game, BattleScreen.this));
                    }
                    else {
                        int drawnCards = battle.endEnemyTurn();
                        refreshHandView(drawnCards);
                    }
                });
            }
        });

        layoutBattlefield();

        this.battleMusic = game.assets.get("audio/music/battle_music.mp3", Music.class);
        battleMusic.setLooping(true);

        this.eliteMusic = game.assets.get("audio/music/elite_music.mp3", Music.class);
        eliteMusic.setLooping(true);

        this.bossMusic = game.assets.get("audio/music/boss_music.mp3", Music.class);
        bossMusic.setLooping(true);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        if (type.equals(MapNodeType.BOSS)) {
            bossMusic.play();
        }
        else if (type.equals(MapNodeType.ELITE)) {
            eliteMusic.play();
        }
        else {
            battleMusic.play();
        }
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);

        playerActor.setStats(battle.getPlayerHealth(), battle.getPlayerMaxHealth(), battle.getPlayerEvade(),
            battle.getPlayerVelocity(), battle.getEnergy(), Battle.ENERGY_PER_TURN);
        enemyActor.setStats(battle.getEnemyHealth(), battle.getEnemyMaxHealth(), battle.getEnemyEvade());
        if (!enemyDefeatFadeStarted && battle.getEnemyHealth() <= 0) {
            enemyDefeatFadeStarted = true;
            enemyActor.setTouchable(Touchable.disabled);
            enemyActor.addAction(Actions.fadeOut(0.5f));
            enemyStatusTable.addAction(Actions.fadeOut(0.5f));
            if (enemyNameTable.getStage() != null) {
                enemyNameTable.clearActions();
                enemyNameTable.addAction(Actions.sequence(Actions.fadeOut(0.5f), Actions.removeActor()));
            }
        }
        updateEnemyStatuses();
        updatePlayerStatuses();
        stage.act(delta);
        layoutBattlefield();
        debugOverlay.update("Battle Screen");
        stage.draw();

        if (leavingBattle) {
            if (playerExitFinished) {
                game.screenStack.pop();
            }
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            DeckScreen existingDeckScreen = game.screenStack.findTopmost(DeckScreen.class);
            if (existingDeckScreen != null) {
                game.screenStack.moveToTop(existingDeckScreen);
            }
            else {
                game.screenStack.push(new DeckScreen(game));
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            game.screenStack.push(new MapScreen(game));
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.screenStack.push(new SettingsScreen(game));
        }
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        layoutBattlefield();
        handActor.layoutHandCards();
    }

    @Override
    public void pause() { }

    @Override
    public void resume() { }

    @Override
    public void hide() {
        battleMusic.stop();
        eliteMusic.stop();
        bossMusic.stop();
    }

    @Override
    public void dispose() {
        stage.dispose();
        titleFont.dispose();
        titleShader.dispose();
        battleMusic.dispose();
        eliteMusic.dispose();
        bossMusic.dispose();
    }

    private void layoutBattlefield() {
        float worldWidth = stage.getViewport().getWorldWidth();
        float worldHeight = stage.getViewport().getWorldHeight();
        float actorY = worldHeight * 0.3f;
        float enemyX = worldWidth - enemyActor.getWidth() - worldWidth * 0.1f;
        enemyActor.setPosition(enemyX, actorY);

        if (!leavingBattle) {
            float playerX = worldWidth * 0.1f;
            playerActor.setPosition(playerX, actorY);
        }

        float statusY = enemyActor.getY() - 40f;
        enemyStatusTable.pack();
        enemyStatusTable.setPosition(enemyActor.getX(), statusY);
        playerStatusTable.pack();
        playerStatusTable.setPosition(playerActor.getX(), statusY);
    }

    private boolean playSelectedCard() {
        if (playingCardAnimation) {
            return false;
        }
        int selectedHandIndex = handActor.getSelectedHandIndex();
        if (selectedHandIndex < 0) {
            return false;
        }
        Card selectedCard = handActor.getSelectedCard();
        Vector2 selectedCardCenter = new Vector2();
        boolean hasSelectedCardCenter = handActor.getSelectedCardStageCenter(selectedCardCenter);

        int evadeBeforePlay = battle.getPlayerEvade();
        int enemyHealthBeforePlay = battle.getEnemyHealth();
        List<String> handBeforePlay = handNames();
        boolean played = battle.playCardFromHand(selectedHandIndex);
        if (!played) {
            handActor.layoutHandCards();
            return false;
        }
        game.logEvent("PLAY", "Turn action", withEndTurn(handBeforePlay), selectedCard.getName());
        boolean shouldPlayAttackSound = battle.getEnemyHealth() < enemyHealthBeforePlay;
        int damageDealt = Math.max(0, enemyHealthBeforePlay - battle.getEnemyHealth());
        boolean shouldPlayEvadeSound = battle.getPlayerEvade() > evadeBeforePlay;
        Battle.BattleResult battleResult = battle.getBattleResult();
        playingCardAnimation = true;
        Runnable playSounds = () -> {
            if (shouldPlayAttackSound) {
                enemyActor.showDamage(damageDealt);
                game.playSound(attackSound, ATTACK_SOUND_VOLUME);
            }
            if (shouldPlayEvadeSound) {
                game.playSound(evadeGainSound, 1f);
            }
        };
        Runnable completeCardAnimation = () -> {
            if (selectedCard != null && selectedCard.getType() == CardType.ATTACK) {
                playerActor.ramEnemy(enemyActor.getX(), playSounds, () -> finalizePlayedCard(battleResult));
            }
            else {
                playSounds.run();
                finalizePlayedCard(battleResult);
            }
        };
        if (selectedCard != null && hasSelectedCardCenter) {
            boolean startedFlickAnimation = playCardFlickAnimation(
                selectedCard,
                selectedCardCenter.x,
                selectedCardCenter.y,
                completeCardAnimation
            );
            if (!startedFlickAnimation) {
                completeCardAnimation.run();
            }
        }
        else {
            completeCardAnimation.run();
        }

        refreshHandView(battle.getLastCardsDrawn());

        return true;
    }

    private boolean isPointerOverEnemy(float stageX, float stageY) {
        return enemyActor.hit(stageX - enemyActor.getX(), stageY - enemyActor.getY(), true) != null;
    }

    private boolean playCardFlickAnimation(Card card, float startStageX, float startStageY, Runnable onComplete) {
        CardFlickAction.Target flickTarget = getFlickTarget(card);
        if (flickTarget == null) {
            return false;
        }

        Vector2 targetCenter = getFlickTargetCenter(flickTarget);
        CardActor flyCard = new CardActor(card, game.skin, game.assets);
        flyCard.setTouchable(Touchable.disabled);
        flyCard.setOrigin(flyCard.getWidth() / 2f, flyCard.getHeight() / 2f);
        flyCard.setPosition(startStageX - flyCard.getWidth() / 2f, startStageY - flyCard.getHeight() / 2f);
        stage.addActor(flyCard);
        flyCard.addAction(new CardFlickAction(
            flyCard.getX(),
            flyCard.getY(),
            targetCenter.x - flyCard.getWidth() / 2f,
            targetCenter.y - flyCard.getHeight() / 2f,
            PLAYED_CARD_FLICK_DURATION,
            flickTarget,
            onComplete
        ));
        return true;
    }

    private void finalizePlayedCard(Battle.BattleResult battleResult) {
        playingCardAnimation = false;
        if (battleResult == Battle.BattleResult.DEFEAT) {
            recordBattleOutcome(battleResult);
            game.screenStack.push(new DeathScreen(game));
        }
        else if (battleResult == Battle.BattleResult.VICTORY) {
            recordBattleOutcome(battleResult);
            game.screenStack.push(new VictoryScreen(game, this));
        }
    }

    private List<String> handNames() {
        List<String> names = new ArrayList<>();
        for (Card card : battle.getHand().getCards()) {
            names.add(card.getName());
        }
        return names;
    }

    private List<String> withEndTurn(List<String> handNames) {
        List<String> options = new ArrayList<>(handNames);
        options.add("End turn");
        return options;
    }

    private void logPlay(String chosen) {
        game.logEvent("PLAY", "Turn action", withEndTurn(handNames()), chosen);
    }

    private void recordBattleOutcome(Battle.BattleResult result) {
        boolean won = result == Battle.BattleResult.VICTORY;
        game.logEvent("BATTLE", (won ? "Battle won" : "Battle lost") + " - HP " + game.player.currentHP + "/" + game.player.maxHP);
        if (!won) {
            game.endRun(RunRecord.DEFEAT);
        } else if (type == MapNodeType.BOSS && game.level.number >= io.github.starterproject.map.Level.MAX_ACTS) {
            game.endRun(RunRecord.COMPLETED);
        }
    }

    void leaveAfterVictory() {
        if (type == MapNodeType.BOSS) {
            game.advanceAct(); // defeating an act's boss starts the next act (nothing happens after the last one)
        }
        leavingBattle = true;
        stage.cancelTouchFocus();
        Gdx.input.setInputProcessor(null);
        playerActor.toFront();
        playerActor.addAction(Actions.delay(0.45f, Actions.run(() -> game.playSound(squishSound, 1f))));
        playerActor.addAction(new PlayerExitAction(
            () -> stage.getViewport().getWorldWidth(),
            () -> playerExitFinished = true
        ));
    }

    private CardFlickAction.Target getFlickTarget(Card card) {
        if (card.getType() == CardType.ATTACK) {
            return CardFlickAction.Target.ENEMY;
        }
        if (card instanceof Defend || card instanceof Shelter
            || (card instanceof io.github.starterproject.cards.StatCard && ((io.github.starterproject.cards.StatCard) card).evade > 0)) {
            return CardFlickAction.Target.PLAYER;
        }
        return null;
    }

    private Vector2 getFlickTargetCenter(CardFlickAction.Target target) {
        if (target == CardFlickAction.Target.ENEMY) {
            return getActorCenter(enemyActor);
        }
        return getActorCenter(playerActor);
    }

    private Vector2 getActorCenter(Actor actor) {
        return new Vector2(actor.getX() + actor.getWidth() / 2f, actor.getY() + actor.getHeight() / 2f);
    }

    private void shakeScreen() {
        stage.getRoot().clearActions();
        stage.getRoot().addAction(new ScreenShakeAction(0.35f, 14f));
    }

    private void refreshHandView(int animatedCards) {
        handActor.setCards(battle.getHand().getCards(), animatedCards);
    }

    private void updateEnemyStatuses() {
        enemyStatusTable.clearChildren();
        List<Status> statuses = getEnemyStatuses();
        for (Status status : statuses) {
            Texture statusTexture = game.assets.get(status.getTexturePath(), Texture.class);
            Image statusImage = new Image(statusTexture);
            Label quantityLabel = new Label(String.valueOf(status.getQuantity()), game.skin);
            enemyStatusTable.add(statusImage).size(28f, 28f).padRight(4f).center();
            enemyStatusTable.add(quantityLabel).padRight(14f).center();
        }
    }

    private void updatePlayerStatuses() {
        playerStatusTable.clearChildren();
        List<Status> statuses = new ArrayList<>();
        if (battle.getWobble() > 0) statuses.add(new Wobble(battle.getWobble()));
        if (battle.getSlippery() > 0) statuses.add(new Slippery(battle.getSlippery()));
        if (battle.getRattle() > 0) statuses.add(new Rattle(battle.getRattle()));
        for (Status status : statuses) {
            Image statusImage = new Image(game.assets.get(status.getTexturePath(), Texture.class));
            Label quantityLabel = new Label(String.valueOf(status.getQuantity()), game.skin);
            playerStatusTable.add(statusImage).size(28f, 28f).padRight(4f).center();
            playerStatusTable.add(quantityLabel).padRight(14f).center();
        }
    }

    private List<Status> getEnemyStatuses() {
        List<Status> statuses = new ArrayList<>();
        BattleEnemy enemy = battle.getEnemy();
        if (enemy.weak > 0) {
            statuses.add(new Weak(enemy.weak));
        }
        if (enemy.vulnerable > 0) {
            statuses.add(new Vulnerable(enemy.vulnerable));
        }
        return statuses;
    }

    private String getRandomEnemyBackground() {
        int randomIndex = game.runRandom.stream("background", game.level.number, game.currentNodeIndex)
            .nextInt(REGULAR_ENEMY_BACKGROUNDS.length);
        return REGULAR_ENEMY_BACKGROUNDS[randomIndex];
    }
}
