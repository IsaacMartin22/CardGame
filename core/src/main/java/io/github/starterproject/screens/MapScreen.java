package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.RunSave;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.map.MapNode;
import io.github.starterproject.actors.MapNodeActor;
import io.github.starterproject.overlays.DebugOverlay;
import io.github.starterproject.overlays.RunInfoOverlay;

import java.util.ArrayList;
import java.util.List;

public class MapScreen implements Screen {
    private final TheGameClass game;     // member
    private final Stage stage;
    private final List<MapNodeActor> mapNodeActors = new ArrayList<>();
    private boolean locked;
    final DebugOverlay debugOverlay;
    final RunInfoOverlay runInfoOverlay;

    public MapScreen(final TheGameClass game, boolean locked) {
        this(game);
        this.locked = locked;
    }

    public MapScreen(final TheGameClass game) {
        this.game = game;
        this.locked = false;
        this.stage = new Stage(new ScreenViewport());

        Image mapBackground = new Image(game.assets.get("backgrounds/map.jpg", Texture.class));
        mapBackground.setPosition(game.stage.getWidth() / 2, game.stage.getHeight() / 2, Align.center);

        Table table = new Table();
        table.setFillParent(true);
        table.top().center();

        stage.addActor(mapBackground);

        for (MapNode node : game.level.nodes) {
            MapNodeActor actor = new MapNodeActor(node, this::openNode, game.skin);
            mapNodeActors.add(actor);
            table.add(actor).width(75).height(75).pad(10);
            table.row();
        }

        this.debugOverlay = new DebugOverlay(stage, game.skin, game);
        this.runInfoOverlay = new RunInfoOverlay(game);
        stage.addActor(runInfoOverlay);

        stage.addActor(table);

    }

    public boolean isLocked() {
        return locked;
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.GOLDENROD);

        stage.act(delta);
        debugOverlay.update("Map Screen");
        stage.draw();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.screenStack.push(new SettingsScreen(game));
        }

        if (!locked) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
                game.screenStack.pop();
            }
        }
        else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.D)) {
                DeckScreen existingDeckScreen = game.screenStack.findTopmost(DeckScreen.class);
                if (existingDeckScreen != null) {
                    game.screenStack.moveToTop(existingDeckScreen);
                }
                else {
                    game.screenStack.push(new DeckScreen(game));
                }
            }
        }
    }

    private void openNode(MapNode node) {
        if (!canOpenNode(node)) {
            return;
        }

        game.nodeEntrySnapshot = RunSave.capture(game);
        game.currentNodeIndex = game.level.nodes.indexOf(node);
        java.util.List<String> available = new ArrayList<>();
        for (MapNode candidate : game.level.nodes) {
            if (canOpenNode(candidate)) available.add(candidate.describe());
        }
        game.logEvent("MAP", "Chose next location", available, node.describe());
        node.visited = true;
        switch (node.getNodeType()) {
            case ENEMY:
            case ELITE:
            case BOSS:
                game.screenStack.push(new BattleScreen(game, node.getNodeType()));
                break;
            case CAMPFIRE:
                game.screenStack.push(new CampfireScreen(game));
                break;
            case ANCIENT:
                game.screenStack.push(new AncientScreen(game));
                break;
            case EVENT:
                game.screenStack.push(new EventScreen(game));
                break;
            case MERCHANT:
                game.screenStack.push(new MerchantScreen(game));
                break;
            case TREASURE:
                game.screenStack.push(new TreasureScreen(game));
                break;
        }
    }

    private boolean canOpenNode(MapNode node) {
        int nodeIndex = game.level.nodes.indexOf(node);
        if (nodeIndex < 0 || node.visited) {
            return false;
        }

        for (int i = nodeIndex + 1; i < game.level.nodes.size(); i++) {
            if (!game.level.nodes.get(i).visited) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        game.nodeEntrySnapshot = null; // back on the map: no node in progress
        for (int i = 0; i < mapNodeActors.size(); i++) {
            mapNodeActors.get(i).setNextLocation(canOpenNode(game.level.nodes.get(i)));
        }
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
        MapNodeActor.disposeTemplates();
    }
}
