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
    private final Table nodeTable = new Table();
    private int shownGeneration = -1;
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

        nodeTable.setFillParent(true);
        nodeTable.top().center();

        stage.addActor(mapBackground);
        populateNodes();

        this.debugOverlay = new DebugOverlay(stage, game.skin, game);
        this.runInfoOverlay = new RunInfoOverlay(game);
        stage.addActor(runInfoOverlay);

        stage.addActor(nodeTable);

    }

    /** (Re)builds the column of map nodes for the current act, shrinking the nodes so long acts still fit. */
    private void populateNodes() {
        nodeTable.clearChildren();
        mapNodeActors.clear();
        int count = Math.max(1, game.level.nodes.size());
        float available = Gdx.graphics.getHeight() - 90f;
        float size = Math.max(24f, Math.min(75f, available / count - 12f));
        float pad = Math.min(10f, size * 0.15f);
        for (MapNode node : game.level.nodes) {
            MapNodeActor actor = new MapNodeActor(node, this::openNode, game.skin);
            mapNodeActors.add(actor);
            nodeTable.add(actor).width(size).height(size).pad(pad);
            nodeTable.row();
        }
        shownGeneration = game.level.generation;
    }

    private void refreshNextLocations() {
        for (int i = 0; i < mapNodeActors.size() && i < game.level.nodes.size(); i++) {
            mapNodeActors.get(i).setNextLocation(canOpenNode(game.level.nodes.get(i)));
        }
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
        populateNodes();
        refreshNextLocations();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        game.nodeEntrySnapshot = null; // back on the map: no node in progress
        if (shownGeneration != game.level.generation) {
            populateNodes(); // a new act started while this screen was covered
        }
        refreshNextLocations();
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
