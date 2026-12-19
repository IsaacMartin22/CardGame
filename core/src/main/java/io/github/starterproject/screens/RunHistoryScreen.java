package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.RunHistory;
import io.github.starterproject.game.RunRecord;
import io.github.starterproject.game.TheGameClass;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Lists previous runs (newest first) and shows the selected run as a book: a summary page, one or more
 * pages per location visited (path options, every turn's hand and plays, rewards, card picks), and an epilogue.
 */
public class RunHistoryScreen implements Screen {
    private static final float LIST_WIDTH = 380f;
    private static final float COVER_PAD = 14f;
    private static final float FLIP_TIME = 0.22f;
    private static final float PAGE_PAD_X = 26f;
    private static final float PAGE_PAD_TOP = 22f;
    private static final float PAGE_PAD_BOTTOM = 44f;
    private static final float CHIP_HEIGHT = 26f;
    private static final float CHIP_GAP = 6f;

    private static final Color PAPER = new Color(0.95f, 0.89f, 0.76f, 1f);
    private static final Color PAPER_EDGE = new Color(0.72f, 0.58f, 0.34f, 1f);
    private static final Color INK = new Color(0.25f, 0.16f, 0.09f, 1f);
    private static final Color COVER = new Color(0.34f, 0.20f, 0.11f, 1f);
    private static final Color CHOSEN = new Color(0.20f, 0.45f, 0.30f, 1f);
    private static final Color DIM = new Color(0.85f, 0.76f, 0.56f, 1f);
    private static final Color END_TURN = new Color(0.55f, 0.23f, 0.18f, 1f);
    private static final Color CREAM = new Color(0.98f, 0.95f, 0.85f, 1f);
    private static final Color WIN = new Color(0.15f, 0.45f, 0.22f, 1f);
    private static final Color LOSS = new Color(0.65f, 0.15f, 0.12f, 1f);

    private final TheGameClass game;
    private final Stage stage;
    private final BitmapFont bodyFont;
    private final BitmapFont titleFont;
    private final Drawable white;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    /** Runs to show (in display order, first = initially selected); null means the player's real history, newest first. */
    private final List<RunRecord> source;
    private final String heading;
    private RunRecord selectedRun;
    private int spread;
    private boolean flipping;
    private List<Group> pages = new ArrayList<>();
    private Group bookHolder;
    private Group leftPage;
    private Group rightPage;
    private float pageWidth;
    private float pageHeight;
    private Label spreadLabel;
    private Image spine;

    /** A set of already-sized actors that is placed on a page as one piece. */
    private static class Block {
        final Actor actor;
        final float height;

        Block(Actor actor, float height) {
            this.actor = actor;
            this.height = height;
        }
    }

    private static class PageSpec {
        final String footer;
        final List<Block> blocks = new ArrayList<>();
        float used;

        PageSpec(String footer) {
            this.footer = footer;
        }
    }

    /** A small rounded label ("chip") drawn with the font and a flat fill. */
    private static class Chip extends Actor {
        private final BitmapFont font;
        private final Drawable fill;
        private final GlyphLayout layout;
        private final Color fillColor;
        private final Color textColor;

        Chip(BitmapFont font, Drawable white, String text, Color fillColor, Color textColor) {
            this.font = font;
            this.fill = white;
            this.fillColor = fillColor;
            this.textColor = textColor;
            this.layout = new GlyphLayout(font, text);
            setSize(layout.width + 18f, CHIP_HEIGHT);
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float alpha = getColor().a * parentAlpha;
            if (fillColor.a > 0f) {
                batch.setColor(fillColor.r, fillColor.g, fillColor.b, fillColor.a * alpha);
                fill.draw(batch, getX(), getY(), getWidth(), getHeight());
                batch.setColor(Color.WHITE);
            }
            font.setColor(textColor.r, textColor.g, textColor.b, textColor.a * alpha);
            font.draw(batch, layout, getX() + (getWidth() - layout.width) / 2f,
                getY() + (getHeight() + layout.height) / 2f);
        }
    }

    public RunHistoryScreen(final TheGameClass game) {
        this(game, null, "Run History");
    }

    /** Shows the given runs (e.g. simulated ones) in the same book, first run selected. */
    public RunHistoryScreen(final TheGameClass game, List<RunRecord> runs, String heading) {
        this.game = game;
        this.source = runs == null ? null : new ArrayList<>(runs);
        this.heading = heading;
        this.stage = new Stage(new ScreenViewport());
        // Same way the skin loads its font: the glyph page lives in the skin atlas as region "default".
        this.bodyFont = new BitmapFont(Gdx.files.internal("default.fnt"), game.skin.getRegion("default"));
        this.bodyFont.getData().setScale(1.05f);
        this.titleFont = new BitmapFont(Gdx.files.internal("default.fnt"), game.skin.getRegion("default"));
        this.titleFont.getData().setScale(1.6f);
        this.white = game.skin.getDrawable("white");

        List<RunRecord> initialRuns = displayRuns();
        if (!initialRuns.isEmpty()) {
            selectedRun = initialRuns.get(0);
        }
        build();
    }

    // ---------------------------------------------------------------- screen layout

    private void build() {
        stage.clear();
        Image backdrop = new Image(game.assets.get("backgrounds/main_menu.png", Texture.class));
        backdrop.setFillParent(true);
        stage.addActor(backdrop);
        Image shade = new Image(white);
        shade.setColor(0.02f, 0.04f, 0.09f, 0.80f);
        shade.setFillParent(true);
        stage.addActor(shade);
        pages = new ArrayList<>();
        leftPage = null;
        rightPage = null;
        flipping = false;

        List<RunRecord> runs = displayRuns();

        Table runList = new Table(game.skin);
        runList.top();
        ButtonGroup<TextButton> group = new ButtonGroup<>();
        group.setMinCheckCount(0);
        group.setMaxCheckCount(1);
        if (runs.isEmpty()) {
            runList.add(new Label("No runs yet.", game.theme.body)).pad(10);
        }
        for (final RunRecord run : runs) {
            TextButton button = new TextButton((run.simulated ? "[SIM] " : "") + dateFormat.format(new Date(run.startedAt)) + "\n"
                + describeOutcome(run) + "  |  Seed " + run.seed, game.theme.toggle);
            button.getLabel().setAlignment(Align.left);
            group.add(button);
            button.setChecked(run == selectedRun);
            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (flipping || run == selectedRun) {
                        return;
                    }
                    selectedRun = run;
                    spread = 0;
                    buildBook();
                }
            });
            runList.add(button).width(LIST_WIDTH - 30f).height(64f).padBottom(6f);
            runList.row();
        }
        ScrollPane listScroll = new ScrollPane(runList, game.theme.scroll);
        listScroll.setScrollingDisabled(true, false);
        listScroll.setFadeScrollBars(false);

        float availW = stage.getWidth() - LIST_WIDTH - 90f;
        float availH = stage.getHeight() - 190f;
        pageWidth = Math.max(260f, (availW - COVER_PAD * 2f) / 2f);
        pageHeight = Math.max(320f, availH - COVER_PAD * 2f);
        bookHolder = new Group();
        bookHolder.setSize(pageWidth * 2f + COVER_PAD * 2f, pageHeight + COVER_PAD * 2f);

        TextButton prev = new TextButton("< Prev", game.theme.button);
        TextButton next = new TextButton("Next >", game.theme.button);
        prev.getLabel().setFontScale(1.1f);
        next.getLabel().setFontScale(1.1f);
        spreadLabel = new Label("", game.theme.body);
        prev.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                turnPage(-1);
            }
        });
        next.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                turnPage(1);
            }
        });
        Table nav = new Table();
        nav.add(prev).width(120f).height(44f).pad(6f);
        nav.add(spreadLabel).width(220f).pad(6f);
        nav.add(next).width(120f).height(44f).pad(6f);

        Table bookColumn = new Table();
        bookColumn.add(bookHolder).size(bookHolder.getWidth(), bookHolder.getHeight());
        bookColumn.row();
        bookColumn.add(nav);

        TextButton back = new TextButton("Back", game.theme.accentButton);
        back.getLabel().setFontScale(1.15f);
        back.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                close();
            }
        });

        Table root = new Table();
        root.setFillParent(true);
        root.pad(20f);
        Label headingLabel = new Label(heading.toUpperCase(), game.theme.title);
        headingLabel.setFontScale(2f);
        root.add(headingLabel).colspan(2).padBottom(2f);
        root.row();
        root.add(new Image(game.theme.divider)).colspan(2).width(360f).height(2f).padBottom(12f);
        root.row();
        root.add(listScroll).width(LIST_WIDTH).expandY().fillY().top();
        root.add(bookColumn).expand().center().padLeft(20f);
        root.row();
        root.add(back).colspan(2).width(200f).height(50f).padTop(6f);
        stage.addActor(root);
        root.validate();

        buildBook();
    }

    private void buildBook() {
        bookHolder.clearChildren();
        pages.clear();
        leftPage = null;
        rightPage = null;

        Image cover = new Image(white);
        cover.setColor(COVER);
        cover.setSize(bookHolder.getWidth(), bookHolder.getHeight());
        bookHolder.addActor(cover);

        if (selectedRun == null) {
            spreadLabel.setText("");
            Label none = new Label("Start a run to fill the book.", game.skin);
            none.setColor(CREAM);
            none.setPosition((bookHolder.getWidth() - none.getPrefWidth()) / 2f, bookHolder.getHeight() / 2f);
            bookHolder.addActor(none);
            return;
        }

        for (PageSpec spec : paginate(selectedRun)) {
            pages.add(renderPage(spec, pages.size() + 1));
        }
        spread = Math.max(0, Math.min(spread, spreadCount() - 1));
        showSpread(spread);
    }

    private List<RunRecord> displayRuns() {
        if (source != null) {
            return new ArrayList<>(source);
        }
        List<RunRecord> runs = RunHistory.all();
        Collections.reverse(runs);
        return runs;
    }

    private int spreadCount() {
        return Math.max(1, (pages.size() + 1) / 2);
    }

    // ---------------------------------------------------------------- page turning

    private void showSpread(int index) {
        removePage(leftPage);
        removePage(rightPage);
        leftPage = pageAt(index * 2, true);
        rightPage = pageAt(index * 2 + 1, false);
        bookHolder.addActor(leftPage);
        bookHolder.addActor(rightPage);
        addSpine();
        updateSpreadLabel();
    }

    private void addSpine() {
        if (spine != null) {
            spine.remove();
        }
        spine = new Image(white);
        spine.setColor(0f, 0f, 0f, 0.55f);
        spine.setSize(4f, pageHeight);
        spine.setPosition(COVER_PAD + pageWidth - 2f, COVER_PAD);
        spine.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        bookHolder.addActor(spine);
    }

    private void turnPage(int direction) {
        if (flipping || selectedRun == null) {
            return;
        }
        int target = spread + direction;
        if (target < 0 || target >= spreadCount()) {
            return;
        }
        flipping = true;
        final Group oldLeft = leftPage;
        final Group oldRight = rightPage;
        final Group newLeft = pageAt(target * 2, true);
        final Group newRight = pageAt(target * 2 + 1, false);

        if (direction > 0) {
            // The right page lifts and folds over the spine; the new right page is revealed underneath.
            bookHolder.addActorBefore(oldRight, newRight);
            oldRight.setOrigin(0f, 0f);
            oldRight.addAction(Actions.sequence(
                Actions.scaleTo(0f, 1f, FLIP_TIME, Interpolation.pow2In),
                Actions.run(() -> {
                    removePage(oldRight);
                    newLeft.setOrigin(pageWidth, 0f);
                    newLeft.setScale(0f, 1f);
                    bookHolder.addActor(newLeft);
                    addSpine();
                    newLeft.addAction(Actions.sequence(
                        Actions.scaleTo(1f, 1f, FLIP_TIME, Interpolation.pow2Out),
                        Actions.run(() -> finishFlip(target, oldLeft, newLeft, newRight))));
                })));
        } else {
            bookHolder.addActorBefore(oldLeft, newLeft);
            oldLeft.setOrigin(pageWidth, 0f);
            oldLeft.addAction(Actions.sequence(
                Actions.scaleTo(0f, 1f, FLIP_TIME, Interpolation.pow2In),
                Actions.run(() -> {
                    removePage(oldLeft);
                    newRight.setOrigin(0f, 0f);
                    newRight.setScale(0f, 1f);
                    bookHolder.addActor(newRight);
                    addSpine();
                    newRight.addAction(Actions.sequence(
                        Actions.scaleTo(1f, 1f, FLIP_TIME, Interpolation.pow2Out),
                        Actions.run(() -> finishFlip(target, oldRight, newLeft, newRight))));
                })));
        }
    }

    private void finishFlip(int target, Group leftover, Group newLeft, Group newRight) {
        removePage(leftover);
        leftPage = newLeft;
        rightPage = newRight;
        spread = target;
        flipping = false;
        showSpread(spread);
    }

    private void removePage(Group page) {
        if (page != null) {
            page.clearActions();
            page.setScale(1f, 1f);
            page.remove();
        }
    }

    private Group pageAt(int index, boolean isLeft) {
        Group page = index < pages.size() ? pages.get(index) : blankPage(isLeft);
        page.setScale(1f, 1f);
        page.setPosition(isLeft ? COVER_PAD : COVER_PAD + pageWidth, COVER_PAD);
        return page;
    }

    private void updateSpreadLabel() {
        int first = spread * 2 + 1;
        int last = Math.min(pages.size(), first + 1);
        spreadLabel.setText("Pages " + first + (last > first ? "-" + last : "") + " of " + pages.size());
        spreadLabel.setAlignment(Align.center);
    }

    // ---------------------------------------------------------------- page rendering

    private Group newPageShell(boolean isLeft) {
        Group page = new Group();
        page.setTransform(true);
        page.setSize(pageWidth, pageHeight);

        Image edge = new Image(white);
        edge.setColor(PAPER_EDGE);
        edge.setSize(pageWidth, pageHeight);
        page.addActor(edge);

        Image paper = new Image(white);
        paper.setColor(PAPER);
        paper.setBounds(3f, 3f, pageWidth - 6f, pageHeight - 6f);
        page.addActor(paper);

        // Soft shading toward the spine.
        Image shade = new Image(white);
        shade.setColor(0f, 0f, 0f, 0.10f);
        shade.setSize(14f, pageHeight - 6f);
        shade.setPosition(isLeft ? pageWidth - 17f : 3f, 3f);
        page.addActor(shade);
        return page;
    }

    private Group blankPage(boolean isLeft) {
        return newPageShell(isLeft);
    }

    private Group renderPage(PageSpec spec, int number) {
        boolean isLeft = number % 2 == 1;
        Group page = newPageShell(isLeft);
        float y = pageHeight - PAGE_PAD_TOP;
        for (Block block : spec.blocks) {
            y -= block.height;
            block.actor.setPosition(PAGE_PAD_X, y);
            page.addActor(block.actor);
        }
        Label footer = styledLabel(truncate(spec.footer, 28) + "   -   " + number, INK, false);
        footer.getColor().a = 0.65f;
        footer.setAlignment(Align.center);
        footer.setWidth(pageWidth);
        footer.setPosition(0f, 12f);
        page.addActor(footer);
        return page;
    }

    private float contentWidth() {
        return pageWidth - PAGE_PAD_X * 2f;
    }

    private float contentHeight() {
        return pageHeight - PAGE_PAD_TOP - PAGE_PAD_BOTTOM;
    }

    // ---------------------------------------------------------------- content blocks

    private Label styledLabel(String text, Color color, boolean title) {
        Label.LabelStyle style = new Label.LabelStyle(title ? titleFont : bodyFont, color);
        return new Label(text, style);
    }

    private Block textBlock(String text, Color color, float gapAfter) {
        Label label = styledLabel(text, color, false);
        label.setWrap(true);
        label.setWidth(contentWidth());
        float height = label.getPrefHeight();
        label.setHeight(height);
        return new Block(label, height + gapAfter);
    }

    private Block bannerBlock(String type, String title) {
        Group group = new Group();
        float iconSize = 52f;
        Texture texture = nodeTexture(type);
        if (texture != null) {
            Image icon = new Image(texture);
            icon.setSize(iconSize, iconSize);
            icon.setPosition(0f, 0f);
            group.addActor(icon);
        }
        Label label = styledLabel(title, INK, true);
        label.setWrap(true);
        label.setWidth(contentWidth() - iconSize - 10f);
        label.setHeight(label.getPrefHeight());
        label.setPosition(iconSize + 10f, (iconSize - label.getHeight()) / 2f);
        group.addActor(label);
        group.setSize(contentWidth(), iconSize);
        return new Block(group, iconSize + 12f);
    }

    private Block ruleBlock() {
        Image rule = new Image(white);
        rule.setColor(INK.r, INK.g, INK.b, 0.35f);
        rule.setSize(contentWidth(), 2f);
        return new Block(rule, 10f);
    }

    /** Chips that wrap onto as many rows as needed. */
    private Block flowBlock(List<Chip> chips, float gapAfter) {
        Group group = new Group();
        float maxWidth = contentWidth();
        List<List<Chip>> rows = new ArrayList<>();
        List<Chip> row = new ArrayList<>();
        float rowWidth = 0f;
        for (Chip chip : chips) {
            if (!row.isEmpty() && rowWidth + CHIP_GAP + chip.getWidth() > maxWidth) {
                rows.add(row);
                row = new ArrayList<>();
                rowWidth = 0f;
            }
            rowWidth += (row.isEmpty() ? 0f : CHIP_GAP) + chip.getWidth();
            row.add(chip);
        }
        if (!row.isEmpty()) {
            rows.add(row);
        }
        float height = rows.size() * CHIP_HEIGHT + Math.max(0, rows.size() - 1) * CHIP_GAP;
        float y = height;
        for (List<Chip> r : rows) {
            y -= CHIP_HEIGHT;
            float x = 0f;
            for (Chip chip : r) {
                chip.setPosition(x, y);
                group.addActor(chip);
                x += chip.getWidth() + CHIP_GAP;
            }
            y -= CHIP_GAP;
        }
        group.setSize(maxWidth, height);
        return new Block(group, height + gapAfter);
    }

    private Chip chip(String text, Color fill, Color textColor) {
        return new Chip(bodyFont, white, text, fill, textColor);
    }

    private Chip labelChip(String text) {
        return chip(text, new Color(0f, 0f, 0f, 0f), INK);
    }

    /** All options as chips; the chosen one is highlighted and the others are dimmed. */
    private List<Chip> optionChips(String prefix, List<String> options, String chosen) {
        List<Chip> chips = new ArrayList<>();
        if (prefix != null) {
            chips.add(labelChip(prefix));
        }
        boolean chosenShown = false;
        for (String option : options) {
            boolean isChosen = !chosenShown && option.equals(chosen);
            chosenShown |= isChosen;
            chips.add(isChosen ? chip(option, CHOSEN, CREAM) : chip(option, DIM, new Color(INK.r, INK.g, INK.b, 0.75f)));
        }
        return chips;
    }

    private Texture nodeTexture(String type) {
        String path;
        switch (type) {
            case "ENEMY": path = "nodes/enemy.png"; break;
            case "ELITE": path = "nodes/elite.png"; break;
            case "BOSS": path = "nodes/boss.png"; break;
            case "CAMPFIRE": path = "nodes/campfire.png"; break;
            case "MERCHANT": path = "nodes/merchant.png"; break;
            case "ANCIENT": path = "nodes/ancient.png"; break;
            case "EVENT":
            case "TREASURE": path = "nodes/event.png"; break;
            default: return null;
        }
        return game.assets.get(path, Texture.class);
    }

    // ---------------------------------------------------------------- pagination

    private List<PageSpec> paginate(RunRecord run) {
        List<PageSpec> specs = new ArrayList<>();
        specs.add(summaryPage(run));

        List<List<RunRecord.Event>> chapters = new ArrayList<>();
        for (RunRecord.Event event : run.events) {
            boolean startsChapter = chapters.isEmpty() || "ACT".equals(event.category)
                || ("MAP".equals(event.category) && !isActOnly(chapters.get(chapters.size() - 1)));
            if (startsChapter) {
                chapters.add(new ArrayList<RunRecord.Event>());
            }
            chapters.get(chapters.size() - 1).add(event);
        }
        for (List<RunRecord.Event> chapter : chapters) {
            addChapter(specs, chapter);
        }

        specs.add(epiloguePage(run));
        return specs;
    }

    /** True for a chapter that holds only an "Act n begins" marker; the next location joins it. */
    private boolean isActOnly(List<RunRecord.Event> chapter) {
        return chapter.size() == 1 && "ACT".equals(chapter.get(0).category);
    }

    private PageSpec summaryPage(RunRecord run) {
        PageSpec page = new PageSpec("Run record");
        page.blocks.add(new Block(titleLabel("Run Record"), 46f));
        page.blocks.add(ruleBlock());

        List<Chip> seed = new ArrayList<>();
        seed.add(labelChip("Seed"));
        seed.add(chip(run.seed, CHOSEN, CREAM));
        page.blocks.add(flowBlock(seed, 10f));

        TextButton copy = new TextButton("Copy seed", game.theme.button);
        copy.setSize(130f, 36f);
        final String seedCode = run.seed;
        copy.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.getClipboard().setContents(seedCode);
            }
        });
        Group copyHolder = new Group();
        copyHolder.setSize(contentWidth(), 36f);
        copyHolder.addActor(copy);
        page.blocks.add(new Block(copyHolder, 46f));

        List<Chip> outcome = new ArrayList<>();
        outcome.add(labelChip("Outcome"));
        outcome.add(chip(describeOutcome(run), outcomeColor(run), CREAM));
        page.blocks.add(flowBlock(outcome, 10f));

        int battlesWon = 0, cardsPlayed = 0, cardsAdded = 0, locations = 0;
        for (RunRecord.Event event : run.events) {
            if ("BATTLE".equals(event.category) && event.title.startsWith("Battle won")) battlesWon++;
            if ("PLAY".equals(event.category) && event.chosen != null && !event.chosen.equals("End turn")) cardsPlayed++;
            if ("CARD_REWARD".equals(event.category) && event.chosen != null && !event.chosen.equals("Skip")) cardsAdded++;
            if ("MAP".equals(event.category)) locations++;
        }
        StringBuilder facts = new StringBuilder();
        if (run.simulated) {
            facts.append("Simulated run (replayed from its seed)\n");
        }
        facts.append("Character: ").append(prettify(run.character));
        facts.append("\nAct reached: ").append(run.floorReached());
        facts.append("\nLocations visited: ").append(locations);
        facts.append("\nBattles won: ").append(battlesWon);
        facts.append("\nCards played: ").append(cardsPlayed);
        facts.append("\nCards added to deck: ").append(cardsAdded);
        facts.append("\n\nStarted: ").append(dateFormat.format(new Date(run.startedAt)));
        if (run.endedAt > 0) {
            facts.append("\nEnded:   ").append(dateFormat.format(new Date(run.endedAt)));
        }
        page.blocks.add(textBlock(facts.toString(), INK, 12f));
        page.blocks.add(textBlock("Turn the page to follow the run from start to finish.", INK, 0f));
        return page;
    }

    private PageSpec epiloguePage(RunRecord run) {
        PageSpec page = new PageSpec("Epilogue");
        page.blocks.add(new Block(titleLabel("The End"), 46f));
        page.blocks.add(ruleBlock());
        String text;
        switch (run.outcome) {
            case RunRecord.DEFEAT:
                text = "The sled lost control and the run ended in defeat in Act " + run.floorReached() + ".";
                break;
            case RunRecord.COMPLETED:
                text = "The final boss fell. The run was completed.";
                break;
            case RunRecord.ABANDONED:
                text = "This run was abandoned when a new one was started over it.";
                break;
            default:
                text = "This run is still in progress. Continue it from the main menu and the story will go on.";
        }
        page.blocks.add(textBlock(text, INK, 12f));
        List<Chip> seed = new ArrayList<>();
        seed.add(labelChip("Seed"));
        seed.add(chip(run.seed, CHOSEN, CREAM));
        page.blocks.add(flowBlock(seed, 0f));
        return page;
    }

    private Actor titleLabel(String text) {
        Label label = styledLabel(text, INK, true);
        label.setSize(label.getPrefWidth(), label.getPrefHeight());
        return label;
    }

    /** Splits one location (starting with its MAP event) into units, then packs the units onto pages. */
    private void addChapter(List<PageSpec> specs, List<RunRecord.Event> chapter) {
        List<List<Block>> units = new ArrayList<>();
        String type = "";
        String title = "Run start";
        int floor = chapter.get(0).floor;

        // Turn state while walking through battle events.
        List<String> hand = null;
        List<String> played = new ArrayList<>();
        boolean turnEnded = false;
        int turnNumber = 0;

        for (RunRecord.Event event : chapter) {
            switch (event.category) {
                case "MAP": {
                    String chosen = event.chosen == null ? "" : event.chosen;
                    type = chosen.contains(" ") ? chosen.substring(0, chosen.indexOf(' ')) : chosen;
                    title = prettify(chosen);
                    List<Block> unit = new ArrayList<>();
                    unit.add(bannerBlock(type, "Act " + floor + ": " + title));
                    unit.add(ruleBlock());
                    unit.add(flowBlock(optionChips("Paths:", prettifyAll(event.options), title), 10f));
                    units.add(unit);
                    break;
                }
                case "ACT": {
                    title = event.title;
                    List<Block> unit = new ArrayList<>();
                    unit.add(bannerBlock("", event.title));
                    unit.add(ruleBlock());
                    units.add(unit);
                    break;
                }
                case "BATTLE": {
                    if (event.title.startsWith("Battle started")) {
                        break;
                    }
                    if (hand != null) {
                        units.add(turnUnit(++turnNumber, hand, played, turnEnded));
                        hand = null;
                        played = new ArrayList<>();
                        turnEnded = false;
                    }
                    boolean won = event.title.startsWith("Battle won");
                    List<Block> unit = new ArrayList<>();
                    unit.add(textBlock(event.title, won ? WIN : LOSS, 12f));
                    units.add(unit);
                    break;
                }
                case "PLAY": {
                    if (hand == null) {
                        hand = new ArrayList<>(event.options);
                        hand.remove("End turn");
                    }
                    played.add(event.chosen);
                    if ("End turn".equals(event.chosen)) {
                        turnEnded = true;
                        units.add(turnUnit(++turnNumber, hand, played, true));
                        hand = null;
                        played = new ArrayList<>();
                        turnEnded = false;
                    }
                    break;
                }
                default: {
                    List<Block> unit = new ArrayList<>();
                    unit.add(textBlock(event.title, INK, 2f));
                    unit.add(flowBlock(optionChips(null, event.options, event.chosen), 12f));
                    units.add(unit);
                }
            }
        }
        if (hand != null) {
            units.add(turnUnit(++turnNumber, hand, played, turnEnded));
        }

        String footer = "Act " + floor + ": " + title;
        PageSpec page = new PageSpec(footer);
        specs.add(page);
        for (List<Block> unit : units) {
            float unitHeight = 0f;
            for (Block block : unit) unitHeight += block.height;
            if (page.used + unitHeight > contentHeight() && !page.blocks.isEmpty()) {
                page = new PageSpec(footer);
                specs.add(page);
                Block cont = textBlock("(continued)", INK, 4f);
                page.blocks.add(cont);
                page.used += cont.height;
            }
            page.blocks.addAll(unit);
            page.used += unitHeight;
        }
    }

    private List<Block> turnUnit(int number, List<String> hand, List<String> played, boolean ended) {
        List<Block> unit = new ArrayList<>();
        unit.add(textBlock("Turn " + number, INK, 2f));
        unit.add(flowBlock(dimChips("Hand:", hand), 4f));
        List<Chip> plays = new ArrayList<>();
        plays.add(labelChip("Played:"));
        boolean any = false;
        for (String card : played) {
            if ("End turn".equals(card)) {
                plays.add(chip("End turn", END_TURN, CREAM));
            } else {
                plays.add(chip(card, CHOSEN, CREAM));
            }
            any = true;
        }
        if (!any) {
            plays.add(chip("nothing", DIM, INK));
        }
        unit.add(flowBlock(plays, 12f));
        return unit;
    }

    private List<Chip> dimChips(String prefix, List<String> options) {
        List<Chip> chips = new ArrayList<>();
        chips.add(labelChip(prefix));
        for (String option : options) {
            chips.add(chip(option, DIM, new Color(INK.r, INK.g, INK.b, 0.75f)));
        }
        return chips;
    }

    // ---------------------------------------------------------------- text helpers

    private String describeOutcome(RunRecord run) {
        switch (run.outcome) {
            case RunRecord.DEFEAT: return "Defeated";
            case RunRecord.COMPLETED: return "Completed";
            case RunRecord.ABANDONED: return "Abandoned";
            default: return "In progress";
        }
    }

    private Color outcomeColor(RunRecord run) {
        switch (run.outcome) {
            case RunRecord.DEFEAT: return LOSS;
            case RunRecord.COMPLETED: return WIN;
            case RunRecord.ABANDONED: return END_TURN;
            default: return new Color(0.35f, 0.40f, 0.55f, 1f);
        }
    }

    /** "ENEMY (RAT)" -> "Enemy (Rat)". */
    private String prettify(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        boolean capitalizeNext = true;
        for (char c : text.toLowerCase().toCharArray()) {
            if (c == '_') {
                out.append(' ');
                capitalizeNext = true;
            } else {
                out.append(capitalizeNext ? Character.toUpperCase(c) : c);
                capitalizeNext = c == ' ' || c == '(';
            }
        }
        return out.toString();
    }

    private List<String> prettifyAll(List<String> values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            result.add(prettify(value));
        }
        return result;
    }

    private String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "...";
    }

    // ---------------------------------------------------------------- Screen

    private void close() {
        game.screenStack.pop();
        dispose();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.10f, 0.08f, 0.07f, 1f);
        stage.act(delta);
        stage.draw();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            close();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) {
            turnPage(1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) {
            turnPage(-1);
        }
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        build();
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
        bodyFont.dispose();
        titleFont.dispose();
    }
}
