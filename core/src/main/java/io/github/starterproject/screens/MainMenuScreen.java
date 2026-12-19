package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.DistanceFieldFont;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.RunSave;
import io.github.starterproject.game.TheGameClass;

public class MainMenuScreen implements Screen {
    private final TheGameClass game;
    private final Stage stage;
    private final Music music;
    private final DistanceFieldFont titleFont;
    private final DistanceFieldFont buttonFont;
    private final ShaderProgram titleShader;
    private final TextButton continueButton;
    private final Cell<TextButton> continueCell;

    public MainMenuScreen(final TheGameClass game) {
        this.game = game;
        this.stage = new Stage(new ScreenViewport());
        this.titleFont = new DistanceFieldFont(Gdx.files.internal("fonts/spire-header.fnt"));
        this.titleFont.setDistanceFieldSmoothing(8f);
        this.buttonFont = new DistanceFieldFont(Gdx.files.internal("fonts/spire-header.fnt"));
        this.buttonFont.setDistanceFieldSmoothing(8f);
        this.titleShader = DistanceFieldFont.createDistanceFieldShader();
        this.stage.getBatch().setShader(titleShader);

        Image backgroundImage = new Image(game.assets.get("backgrounds/main_menu.png", Texture.class));
        backgroundImage.setFillParent(true);

        Label.LabelStyle titleStyle = new Label.LabelStyle(game.skin.get(Label.LabelStyle.class));
        titleStyle.font = titleFont;
        Label titleLabel = new Label("SPIRE SLEIGHER", titleStyle);
        titleLabel.setSize(1000, 200);
        titleLabel.setFontScale(1.20f);
        titleLabel.setColor(new Color(0.25f, 0.84f, 0.48f, 1f));

        Table table = new Table(game.skin);
        table.setFillParent(true);

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle(
            game.skin.get(TextButton.TextButtonStyle.class));
        buttonStyle.font = buttonFont;
        buttonStyle.fontColor = Color.CHARTREUSE;
        buttonStyle.up = null;
        buttonStyle.down = null;
        buttonStyle.checked = null;
        buttonStyle.over = game.skin.newDrawable("white", Color.PURPLE);
        buttonStyle.disabled = null;

        continueButton = new TextButton("CONTINUE", buttonStyle);
        TextButton playButton = new TextButton("PLAY", buttonStyle);
        TextButton historyButton = new TextButton("RUN HISTORY", buttonStyle);
        TextButton simulatorButton = new TextButton("SIMULATOR", buttonStyle);
        TextButton settingsButton = new TextButton("SETTINGS", buttonStyle);
        TextButton quitButton = new TextButton("QUIT", buttonStyle);

        table.bottom().left();

        table.row();
        table.add(titleLabel).width(1100).height(200).padLeft(100);
        table.row();
        table.row();
        table.row();
        table.row();
        table.row();
        table.row();
        continueCell = table.add(continueButton).width(400).height(80).pad(10).left();
        table.row();
        table.add(playButton).width(400).height(80).pad(10).left();
        table.row();
        table.add(historyButton).width(400).height(80).pad(10).left();
        table.row();
        table.add(simulatorButton).width(400).height(80).pad(10).left();
        table.row();
        table.add(settingsButton).width(400).height(80).pad(10).left();
        table.row();
        table.add(quitButton).width(400).height(80).pad(10).left();

        continueButton.getLabel().setAlignment(Align.left);
        playButton.getLabel().setAlignment(Align.left);
        historyButton.getLabel().setAlignment(Align.left);
        simulatorButton.getLabel().setAlignment(Align.left);
        settingsButton.getLabel().setAlignment(Align.left);
        quitButton.getLabel().setAlignment(Align.left);

        continueButton.getLabel().setFontScale(0.6f);
        playButton.getLabel().setFontScale(0.6f);
        historyButton.getLabel().setFontScale(0.6f);
        simulatorButton.getLabel().setFontScale(0.6f);
        settingsButton.getLabel().setFontScale(0.6f);
        quitButton.getLabel().setFontScale(0.6f);

        stage.addActor(backgroundImage);
        stage.addActor(table);

        playButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (RunSave.exists()) {
                    showNewRunWarning(titleStyle, buttonStyle);
                } else {
                    startNewRun();
                }
            }
        });

        continueButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (game.loadRun()) {
                    game.screenStack.push(new MapScreen(game, true));
                    music.stop();
                } else {
                    showMessage("Could not load the saved run.");
                    updateContinueButton();
                }
            }
        });

        historyButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.push(new RunHistoryScreen(game));
            }
        });

        simulatorButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.push(new SimulatorScreen(game));
            }
        });

        settingsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                openSettings();
                //dispose();
            }
        });

        quitButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.exit();
            }
        });

        this.music = game.assets.get("audio/music/ice_music.mp3", Music.class);
        music.setLooping(true);
    }

    private void startNewRun() {
        game.startNewRun();
        game.screenStack.push(new MapScreen(game, true));
        music.stop();
    }

    /** Modal confirmation shown when starting a new run would erase the saved one. */
    private void showNewRunWarning(Label.LabelStyle labelStyle, TextButton.TextButtonStyle buttonStyle) {
        Image dim = new Image(game.skin.newDrawable("white", new Color(0f, 0f, 0f, 0.7f)));
        dim.setTouchable(Touchable.enabled); // swallow clicks on the menu behind

        Label warning = new Label("STARTING A NEW RUN WILL ERASE YOUR SAVED RUN.\nTHIS CANNOT BE UNDONE.", labelStyle);
        warning.setAlignment(Align.center);
        warning.setFontScale(0.45f);
        warning.setColor(Color.SALMON);

        TextButton confirm = new TextButton("ERASE AND START", buttonStyle);
        TextButton cancel = new TextButton("CANCEL", buttonStyle);
        confirm.getLabel().setFontScale(0.45f);
        cancel.getLabel().setFontScale(0.45f);

        Table modal = new Table(game.skin);
        modal.setBackground(game.skin.newDrawable("white", new Color(0.08f, 0.08f, 0.12f, 1f)));
        modal.add(warning).colspan(2).pad(30).padBottom(10);
        modal.row();
        modal.add(confirm).width(420).height(90).pad(20);
        modal.add(cancel).width(300).height(90).pad(20);

        Table root = new Table();
        root.add(modal);

        Stack overlay = new Stack();
        overlay.setFillParent(true);
        overlay.add(dim);
        overlay.add(root);
        stage.addActor(overlay);

        confirm.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                overlay.remove();
                startNewRun();
            }
        });
        cancel.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                overlay.remove();
            }
        });
    }

    /** Shows a short message near the bottom of the screen that fades away. */
    private void showMessage(String text) {
        Label.LabelStyle style = new Label.LabelStyle(buttonFont, Color.SALMON);
        Label label = new Label(text, style);
        label.setFontScale(0.4f);
        label.pack();
        label.setPosition((stage.getWidth() - label.getWidth()) / 2f, 40f);
        label.addAction(com.badlogic.gdx.scenes.scene2d.actions.Actions.sequence(
            com.badlogic.gdx.scenes.scene2d.actions.Actions.delay(2.5f),
            com.badlogic.gdx.scenes.scene2d.actions.Actions.fadeOut(0.5f),
            com.badlogic.gdx.scenes.scene2d.actions.Actions.removeActor()));
        stage.addActor(label);
    }

    private void updateContinueButton() {
        boolean hasSave = RunSave.exists();
        continueButton.setVisible(hasSave);
        continueCell.height(hasSave ? 80 : 0).pad(hasSave ? 10 : 0);
        continueCell.getTable().invalidate();
    }

    private void openSettings() {
        game.screenStack.push(new SettingsScreen(game));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        updateContinueButton();
        music.play();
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
        titleFont.dispose();
        titleShader.dispose();
        music.dispose();
    }
}
