package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.actors.CardActor;
import io.github.starterproject.cards.Card;
import io.github.starterproject.cards.Debilitate;
import io.github.starterproject.cards.Search;
import io.github.starterproject.cards.Shelter;
import io.github.starterproject.cards.Skewer;
import io.github.starterproject.cards.Sunder;
import io.github.starterproject.game.CardRewards;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.overlays.RunInfoOverlay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class CardRewardsScreen implements Screen {
    private final TheGameClass game;
    private final Stage stage;
    private final Screen backgroundScreen;
    private final Texture dimTexture;
    private final RunInfoOverlay runInfoOverlay;
    private boolean picked;

    public CardRewardsScreen(final TheGameClass game) {
        this.game = game;
        this.backgroundScreen = game.screenStack.peekBelowTop();
        this.stage = new Stage(new ScreenViewport());
        this.runInfoOverlay = new RunInfoOverlay(game);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(0f, 0f, 0f, 0.6f);
        pixmap.fill();
        this.dimTexture = new Texture(pixmap);
        pixmap.dispose();

        Image background = new Image(dimTexture);
        background.setFillParent(true);
        background.setTouchable(Touchable.enabled);

        Table root = new Table();
        root.setFillParent(true);
        root.center();
        root.defaults().pad(18f);

        Table cardRow = new Table();
        cardRow.defaults().pad(18f);

        final List<Card> choices = createCardChoices();
        final List<String> optionNames = new ArrayList<>();
        for (Card choice : choices) optionNames.add(choice.getName());
        optionNames.add("Skip");
        for (Card card : choices) {
            final CardActor cardActor = new CardActor(card, game.skin, game.assets);
            cardActor.setTouchable(Touchable.enabled);
            cardActor.setOrigin(Align.center);
            cardActor.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) {
                        cardActor.setScale(1.15f);
                    }
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    super.exit(event, x, y, pointer, toActor);
                    if (pointer == -1) {
                        cardActor.setScale(1f);
                    }
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (picked) {
                        return;
                    }
                    picked = true;
                    game.logEvent("CARD_REWARD", "Card reward", optionNames, card.getName());
                    game.deck.addCardToDeck(card);
                    game.screenStack.pop();
                    dispose();
                }
            });
            cardRow.add(cardActor).width(cardActor.getWidth()).height(cardActor.getHeight());
        }

        TextButton skipButton = new TextButton("Skip", game.skin);
        skipButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (picked) {
                    return;
                }
                picked = true;
                game.logEvent("CARD_REWARD", "Card reward", optionNames, "Skip");
                game.screenStack.pop();
                dispose();
            }
        });

        root.add(cardRow);
        root.row();
        root.add(skipButton).width(140f).height(60f).padTop(8f);
        stage.addActor(background);
        stage.addActor(runInfoOverlay);
        stage.addActor(root);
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

    private List<Card> createCardChoices() {
        return CardRewards.generateChoices(
            game.runRandom.stream("cardreward", game.level.number, game.currentNodeIndex));
    }
}
