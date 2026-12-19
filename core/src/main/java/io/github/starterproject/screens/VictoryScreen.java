package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.overlays.RunInfoOverlay;

public class VictoryScreen implements Screen {
    private final TheGameClass game;
    private final Stage stage;
    private final Screen backgroundScreen;
    private final Texture dimTexture;
    private final RunInfoOverlay runInfoOverlay;

    private final java.util.Set<String> claimed = new java.util.HashSet<>();

    private java.util.List<String> remainingRewards() {
        java.util.List<String> options = new java.util.ArrayList<>();
        for (String reward : new String[] {"Gold", "Card Selection"}) {
            if (!claimed.contains(reward)) options.add(reward);
        }
        return options;
    }

    public VictoryScreen(final TheGameClass game, BattleScreen battleScreen) {
        this.game = game;
        this.backgroundScreen = battleScreen;
        this.stage = new Stage(new ScreenViewport());
        this.runInfoOverlay = new RunInfoOverlay(game);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(0f, 0f, 0f, 0.6f);
        pixmap.fill();
        this.dimTexture = new Texture(pixmap);
        pixmap.dispose();

        Image dimOverlay = new Image(dimTexture);
        dimOverlay.setFillParent(true);
        dimOverlay.setTouchable(Touchable.enabled);

        Table modal = new Table(game.skin);
        modal.setBackground(game.theme.panel);
        modal.pad(24f);
        modal.defaults().width(220).height(56).pad(8);

        TextButton rewardOne = new TextButton("Gold", game.theme.button);
        TextButton rewardTwo = new TextButton("Card Selection", game.theme.button);
        TextButton continueButton = new TextButton("Resume", game.theme.button);

        Label title = new Label("VICTORY", game.theme.title);
        title.setFontScale(1.9f);
        modal.add(title).padBottom(12);
        modal.row();
        modal.add(rewardOne);
        modal.row();
        modal.add(rewardTwo);
        modal.row();
        modal.add(continueButton);

        Table root = new Table();
        root.setFillParent(true);
        root.center();
        root.add(modal).width(300).pad(20);

        stage.addActor(dimOverlay);
        stage.addActor(runInfoOverlay);
        stage.addActor(root);

        rewardOne.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (!rewardOne.isDisabled()) {
                    game.logEvent("REWARD", "Battle reward", remainingRewards(), "Gold");
                    claimed.add("Gold");
                    game.player.gold += 5;
                }
                rewardOne.setDisabled(true);
                rewardOne.setChecked(true);
            }
        });

        rewardTwo.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (!rewardTwo.isDisabled()) {
                    game.logEvent("REWARD", "Battle reward", remainingRewards(), "Card Selection");
                    claimed.add("Card Selection");
                    game.screenStack.push(new CardRewardsScreen(game));
                }
                rewardTwo.setDisabled(true);
                rewardTwo.setChecked(true);
            }
        });

        continueButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.pop();
                battleScreen.leaveAfterVictory();
                dispose();
            }
        });
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 0f);

        if (backgroundScreen != null) {
            backgroundScreen.render(delta);
        }

        stage.act(delta);
        stage.draw();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.screenStack.push(new SettingsScreen(game));
        }
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void hide() {
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        stage.dispose();
        dimTexture.dispose();
    }
}
