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
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.ui.UiTheme;

public class SettingsScreen implements Screen {
    private final TheGameClass game;
    private final Stage stage;
    private final Screen backgroundScreen;
    private final Texture dimTexture;

    public SettingsScreen(final TheGameClass game) {
        this.game = game;
        this.backgroundScreen = game.screenStack.peek();
        this.stage = new Stage(new ScreenViewport());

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
        modal.pad(26f);
        modal.defaults().width(220).height(52).pad(7);

        TextButton resumeButton = new TextButton("Resume", game.theme.button);
        TextButton controls = new TextButton("Controls", game.theme.button);
        TextButton credits = new TextButton("Credits", game.theme.button);
        TextButton saveAndQuit = new TextButton("Save and Quit", game.theme.accentButton);
        for (TextButton button : new TextButton[] {resumeButton, controls, credits, saveAndQuit}) {
            button.getLabel().setFontScale(1.15f);
        }
        Slider masterVolume = new Slider(0f, 1f, 0.01f, false, game.theme.slider);
        Slider musicVolume = new Slider(0f, 1f, 0.01f, false, game.theme.slider);
        masterVolume.setValue(game.masterVolume);
        musicVolume.setValue(game.musicVolume);

        Label title = new Label("SETTINGS", game.theme.title);
        title.setFontScale(1.9f);
        modal.add(title).height(40).padBottom(2);
        modal.row();
        modal.add(new Image(game.theme.divider)).width(240).height(2).padBottom(10);
        modal.row();
        Label masterLabel = new Label("Master Volume", game.theme.body);
        masterLabel.setColor(UiTheme.ICE_DIM);
        Label musicLabel = new Label("Music Volume", game.theme.body);
        musicLabel.setColor(UiTheme.ICE_DIM);
        modal.add(masterLabel).height(24).pad(2);
        modal.row();
        modal.add(masterVolume).width(240).height(30).pad(2);
        modal.row();
        modal.add(musicLabel).height(24).padTop(8).pad(2);
        modal.row();
        modal.add(musicVolume).width(240).height(30).pad(2);
        modal.row();
        modal.add(new Image(game.theme.divider)).width(240).height(2).padTop(10).padBottom(6);
        modal.row();
        modal.add(resumeButton);
        modal.row();
        modal.add(controls);
        modal.row();
        modal.add(credits);
        if (!(backgroundScreen instanceof MainMenuScreen)) {
            modal.row();
            modal.add(saveAndQuit);
        }

        Table root = new Table();
        root.setFillParent(true);
        root.center();
        root.add(modal).width(300).pad(20);

        stage.addActor(dimOverlay);
        stage.addActor(root);

        masterVolume.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                game.setMasterVolume(masterVolume.getValue());
            }
        });

        musicVolume.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                game.setMusicVolume(musicVolume.getValue());
            }
        });

        resumeButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.pop();
                dispose();
            }
        });

        controls.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.push(new ControlsScreen(game));
            }
        });

        credits.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.screenStack.push(new CreditsScreen(game));
            }
        });

        saveAndQuit.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.saveRun(!(backgroundScreen instanceof MapScreen));
                game.screenStack.popToRoot();
                dispose();
            }
        });
    }

    @Override
    public void render(float delta) {
        if (backgroundScreen != null) {
            backgroundScreen.render(delta);
        }

        stage.act(delta);
        stage.draw();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.screenStack.pop();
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
