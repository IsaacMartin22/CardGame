package io.github.starterproject.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.starterproject.game.CardRewards;
import io.github.starterproject.game.RunRandom;
import io.github.starterproject.game.RunRecord;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.sim.BotStyle;
import io.github.starterproject.sim.CohortConfig;
import io.github.starterproject.sim.CohortStats;
import io.github.starterproject.sim.Effect;
import io.github.starterproject.sim.SimulationJob;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Balance simulator: plays thousands of seeded runs with a bot and aggregates how each card performs,
 * controlling for card selection. Any interesting group of runs can be replayed and opened in the Run History book.
 */
public class SimulatorScreen implements Screen {
    private static final float CONFIG_WIDTH = 340f;
    private static final int VIEW_COUNT = 25;
    private static final Color GOOD = new Color(0.45f, 0.9f, 0.5f, 1f);
    private static final Color BAD = new Color(1f, 0.5f, 0.45f, 1f);
    private static final Color NEUTRAL = new Color(0.8f, 0.8f, 0.8f, 1f);
    private static final Color HEADING = new Color(0.95f, 0.85f, 0.45f, 1f);

    private static final String MODE_RANDOM = "Random picks (compare within runs)";
    private static final String MODE_COMPARE = "Compare strategies (forced picks)";

    private final TheGameClass game;
    private final Stage stage;
    private final SelectBox<String> modeBox;
    private final SelectBox<String> botBox;
    private final TextField runsField;
    private final TextField seedField;
    private final TextButton runButton;
    private final TextButton cancelButton;
    private final Label statusLabel;
    private final ProgressBar progressBar;
    private final Table resultsTable = new Table();
    private final ScrollPane resultsScroll;

    private SimulationJob job;
    /** Sort state of the two result tables. Default: loss rate, lowest first. */
    private int battleSortCol = 4;
    private boolean battleSortAsc = true;
    private int compSortCol = -1;
    private boolean compSortAsc = true;
    private float refreshTimer;
    private boolean finishedHandled = true;

    public SimulatorScreen(final TheGameClass game) {
        this.game = game;
        this.stage = new Stage(new ScreenViewport());

        modeBox = new SelectBox<>(game.theme.selectBox);
        modeBox.setItems(MODE_RANDOM, MODE_COMPARE);
        botBox = new SelectBox<>(game.theme.selectBox);
        botBox.setItems(BotStyle.RANDOM.label, BotStyle.GREEDY.label);
        runsField = new TextField("2000", game.theme.textField);
        runsField.setTextFieldFilter(new TextField.TextFieldFilter.DigitsOnlyFilter());
        seedField = new TextField("", game.theme.textField);
        seedField.setMessageText("blank = random");
        runButton = new TextButton("Run simulation", game.theme.button);
        cancelButton = new TextButton("Cancel", game.theme.button);
        cancelButton.setDisabled(true);
        statusLabel = new Label("Idle.", game.skin);
        statusLabel.setWrap(true);
        progressBar = new ProgressBar(0f, 1f, 0.001f, false, game.theme.progressBar);

        Label explanation = new Label(
            "Random picks: every card reward is picked at random, so runs that took a card can be fairly compared "
                + "with runs that were offered it but took another (matched by reward number).\n\n"
                + "Compare strategies: separate groups of runs that never pick, pick randomly, or always take one specific "
                + "card. Every group plays the same seeds (same maps, shuffles and offers).\n\n"
                + "Notes: uses the game's real battle code (3 energy per turn, 1 per card) over all 3 acts; enemies get stronger each act and there is no healing yet. Weak/Vulnerable "
                + "do not change damage yet, so those cards may measure as having no effect. The Greedy bot plays "
                + "in a fixed priority order, so it is a simple baseline rather than an optimal player.",
            game.skin);
        explanation.setWrap(true);
        explanation.setColor(NEUTRAL);

        Table config = new Table(game.skin);
        config.top().left();
        config.defaults().left().padBottom(6f);
        config.add(new Label("Mode", game.skin)).row();
        config.add(modeBox).width(CONFIG_WIDTH).row();
        config.add(new Label("Runs (per group)", game.skin)).row();
        config.add(runsField).width(CONFIG_WIDTH).row();
        config.add(new Label("Bot", game.skin)).row();
        config.add(botBox).width(CONFIG_WIDTH).row();
        config.add(new Label("Seed (base-36 code)", game.skin)).row();
        config.add(seedField).width(CONFIG_WIDTH).row();
        Table buttons = new Table();
        buttons.add(runButton).width(CONFIG_WIDTH * 0.6f).height(44f).padRight(8f);
        buttons.add(cancelButton).width(CONFIG_WIDTH * 0.35f).height(44f);
        config.add(buttons).padTop(6f).row();
        config.add(progressBar).width(CONFIG_WIDTH).padTop(6f).row();
        config.add(statusLabel).width(CONFIG_WIDTH).row();
        config.add(explanation).width(CONFIG_WIDTH).padTop(10f).row();

        resultsTable.top().left();
        resultsTable.defaults().left().pad(3f);
        resultsScroll = new ScrollPane(resultsTable, game.theme.scroll);
        resultsScroll.setFadeScrollBars(false);
        resultsScroll.setScrollingDisabled(false, false);

        TextButton back = new TextButton("Back", game.theme.accentButton);
        back.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                close();
            }
        });

        Image backdrop = new Image(game.assets.get("backgrounds/main_menu.png", Texture.class));
        backdrop.setFillParent(true);
        stage.addActor(backdrop);
        Image shade = new Image(game.skin.getDrawable("white"));
        shade.setColor(0.02f, 0.04f, 0.09f, 0.82f);
        shade.setFillParent(true);
        stage.addActor(shade);

        Table root = new Table();
        root.setFillParent(true);
        root.pad(20f);
        Label headingLabel = new Label("BALANCE SIMULATOR", game.theme.title);
        headingLabel.setFontScale(2f);
        root.add(headingLabel).colspan(2).padBottom(2f);
        root.row();
        root.add(new Image(game.theme.divider)).colspan(2).width(420f).height(2f).padBottom(12f);
        root.row();
        ScrollPane configScroll = new ScrollPane(config, game.theme.scroll);
        configScroll.setScrollingDisabled(true, false);
        root.add(configScroll).width(CONFIG_WIDTH + 30f).expandY().fillY().top();
        root.add(resultsScroll).expand().fill().padLeft(20f);
        root.row();
        root.add(back).colspan(2).width(200f).height(50f).padTop(8f);
        stage.addActor(root);

        runButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                startSimulation();
            }
        });
        cancelButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (job != null) job.cancel();
            }
        });

        resultsTable.add(new Label("Choose settings and press \"Run simulation\".", game.skin)).left();
    }

    // ---------------------------------------------------------------- running

    private void startSimulation() {
        if (job != null && !job.isDone()) {
            return;
        }
        int runs = 2000;
        try {
            runs = Integer.parseInt(runsField.getText().trim());
        } catch (NumberFormatException ignored) {
        }
        runs = Math.max(1, Math.min(100000, runs));
        runsField.setText(String.valueOf(runs));

        long baseSeed = parseSeed(seedField.getText());
        BotStyle bot = botBox.getSelectedIndex() == 0 ? BotStyle.RANDOM : BotStyle.GREEDY;

        List<CohortConfig> cohorts = new ArrayList<>();
        if (MODE_RANDOM.equals(modeBox.getSelected())) {
            cohorts.add(new CohortConfig("Random picks", CohortConfig.Pick.RANDOM, null));
        } else {
            cohorts.add(new CohortConfig("Never pick a card", CohortConfig.Pick.SKIP, null));
            cohorts.add(new CohortConfig("Random picks", CohortConfig.Pick.RANDOM, null));
            for (String card : CardRewards.POOL_NAMES) {
                cohorts.add(new CohortConfig("Always take " + card, CohortConfig.Pick.FORCED, card));
            }
        }

        // Keep the total number of runs (and the memory used to remember them) reasonable.
        int cap = Math.max(1, 600000 / cohorts.size());
        if (runs > cap) {
            runs = cap;
            runsField.setText(String.valueOf(runs));
        }

        job = new SimulationJob(cohorts, bot, runs, baseSeed);
        finishedHandled = false;
        runButton.setDisabled(true);
        cancelButton.setDisabled(false);
        refreshTimer = 0f;
        renderResults();
    }

    private long parseSeed(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return RunRandom.fresh().stream("simseed").nextLong() & Long.MAX_VALUE;
        }
        try {
            return RunRandom.fromCode(trimmed).stream("simseed").nextLong() & Long.MAX_VALUE;
        } catch (NumberFormatException e) {
            return RunRandom.fromCode(Long.toString(Math.abs((long) trimmed.hashCode()), 36)).stream("simseed").nextLong() & Long.MAX_VALUE;
        }
    }

    private void updateProgress() {
        if (job == null) {
            return;
        }
        float fraction = job.totalRuns() == 0 ? 1f : (float) job.completedRuns() / job.totalRuns();
        progressBar.setValue(fraction);
        statusLabel.setText((job.isDone() ? (job.isCancelled() ? "Cancelled at " : "Finished: ") : "Simulating... ")
            + job.completedRuns() + " / " + job.totalRuns() + " runs");
    }

    // ---------------------------------------------------------------- results

    private void renderResults() {
        float scrollY = resultsScroll.getScrollY();
        resultsTable.clearChildren();
        if (job == null) {
            return;
        }

        if (job.cohorts.size() == 1) {
            renderSingleCohort(job.stats.get(0), 0);
        } else {
            renderComparison();
        }
        resultsScroll.layout();
        resultsScroll.setScrollY(scrollY);
    }

    private void heading(String text) {
        Label label = new Label(text, game.skin);
        label.setColor(HEADING);
        resultsTable.add(label).colspan(8).left().padTop(14f).row();
    }

    private void note(String text) {
        Label label = new Label(text, game.skin);
        label.setColor(NEUTRAL);
        label.setWrap(true);
        resultsTable.add(label).colspan(8).left().width(Math.max(400f, stage.getWidth() - CONFIG_WIDTH - 140f)).row();
    }

    private Label cell(String text, Color color) {
        Label label = new Label(text, game.skin);
        label.setColor(color);
        return label;
    }

    /** Clickable column headers: click to sort by a column, click again to reverse. */
    private void sortableHeader(final boolean battleTable, String... names) {
        int sortCol = battleTable ? battleSortCol : compSortCol;
        boolean asc = battleTable ? battleSortAsc : compSortAsc;
        for (int c = 0; c < names.length; c++) {
            final int col = c;
            String text = names[c] + (c == sortCol ? (asc ? " ^" : " v") : "");
            Label label = cell(text, HEADING);
            if (!names[c].isEmpty()) {
                label.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled); // labels ignore clicks by default
                label.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        if (battleTable) {
                            if (battleSortCol == col) battleSortAsc = !battleSortAsc;
                            else { battleSortCol = col; battleSortAsc = true; }
                        } else {
                            if (compSortCol == col) compSortAsc = !compSortAsc;
                            else { compSortCol = col; compSortAsc = true; }
                        }
                        renderResults();
                    }
                });
            }
            resultsTable.add(label).padRight(14f);
        }
        resultsTable.row();
    }

    /**
     * Order of the rows after sorting. Column 0 sorts by name; other columns by {@code values[row][column]},
     * with rows that have no valid value always last. A sort column of -1 keeps the original order.
     */
    private Integer[] sortedRows(String[] names, double[][] values, boolean[][] valid, int sortCol, final boolean asc) {
        Integer[] order = new Integer[names.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        if (sortCol < 0) {
            return order;
        }
        final int col = sortCol;
        final String[] rowNames = names;
        final double[][] vals = values;
        final boolean[][] ok = valid;
        java.util.Arrays.sort(order, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                if (col == 0) {
                    int c = rowNames[a].compareToIgnoreCase(rowNames[b]);
                    return asc ? c : -c;
                }
                boolean va = ok[a][col];
                boolean vb = ok[b][col];
                if (!va || !vb) {
                    return va == vb ? 0 : (va ? -1 : 1);
                }
                int c = Double.compare(vals[a][col], vals[b][col]);
                return asc ? c : -c;
            }
        });
        return order;
    }

    private void renderSingleCohort(CohortStats cs, int cohortIndex) {
        heading("Overall (" + cs.runs + " runs, base seed " + new RunRandom(job.baseSeed).code() + ")");
        resultsTable.add(cell(String.format(Locale.ROOT,
            "Completion %.1f%%   Avg final HP %.1f +/- %.1f   Avg battles won %.2f   Avg turns %.1f",
            pct(cs.completed, cs.runs), cs.finalHp.mean(), 1.96 * cs.finalHp.stdErr(),
            cs.battlesWon.mean(), cs.turns.mean()), Color.WHITE)).colspan(8).left().row();
        addViewWorstButton("View " + VIEW_COUNT + " worst runs", cohortIndex, 0, 0);

        heading("In battle: battles where the deck had a picked copy vs battles without (same battle number)");
        note("Negative HP lost / turns / losses = the card made fights easier. Gray values are within noise "
            + "(95% interval includes 0). Click a column header to sort.");
        sortableHeader(true, "Card", "Battles with", "HP lost", "Turns", "Loss rate", "");

        int n = CardRewards.POOL_NAMES.size();
        String[] names = new String[n];
        double[][] values = new double[n][5];
        boolean[][] valid = new boolean[n][5];
        Effect[][] effects = new Effect[n][3];
        for (int c = 0; c < n; c++) {
            names[c] = CardRewards.POOL_NAMES.get(c);
            effects[c][0] = cs.battleEffect(c, CohortStats.METRIC_HP_LOST);
            effects[c][1] = cs.battleEffect(c, CohortStats.METRIC_TURNS);
            effects[c][2] = cs.battleEffect(c, CohortStats.METRIC_LOSS);
            values[c][1] = cs.battlesWith(c);
            valid[c][1] = true;
            for (int k = 0; k < 3; k++) {
                values[c][2 + k] = effects[c][k].diff;
                valid[c][2 + k] = effects[c][k].valid;
            }
        }
        for (int c : sortedRows(names, values, valid, battleSortCol, battleSortAsc)) {
            resultsTable.add(cell(names[c], Color.WHITE));
            resultsTable.add(cell(String.valueOf(cs.battlesWith(c)), NEUTRAL));
            resultsTable.add(effectLabel(effects[c][0], 1.0, "", false));
            resultsTable.add(effectLabel(effects[c][1], 1.0, "", false));
            resultsTable.add(effectLabel(effects[c][2], 100.0, "%", false));
            addViewCardButton(cohortIndex, names[c]);
            resultsTable.row();
        }
    }

    private void renderComparison() {
        CohortStats baseline = job.stats.get(0);
        heading("Strategies (each plays the same " + baseline.runs + " seeds; differences are paired by seed, base seed "
            + new RunRandom(job.baseSeed).code() + ")");
        note("Compared with \"" + baseline.config.label + "\". Gray values are within noise (95% interval includes 0). "
            + "Click a column header to sort.");
        sortableHeader(false, "Strategy", "Completion", "Avg final HP", "Final HP vs base", "Completion vs base", "Avg turns", "");

        int n = job.stats.size();
        String[] names = new String[n];
        double[][] values = new double[n][6];
        boolean[][] valid = new boolean[n][6];
        Effect[] hpEffect = new Effect[n];
        Effect[] doneEffect = new Effect[n];
        for (int i = 0; i < n; i++) {
            CohortStats cs = job.stats.get(i);
            names[i] = cs.config.label;
            values[i][1] = pct(cs.completed, cs.runs);
            values[i][2] = cs.finalHp.mean();
            values[i][5] = cs.turns.mean();
            valid[i][1] = valid[i][2] = valid[i][5] = true;
            if (i > 0) {
                hpEffect[i] = pairedEffect(0, i, false);
                doneEffect[i] = pairedEffect(0, i, true);
                values[i][3] = hpEffect[i].diff;
                valid[i][3] = hpEffect[i].valid;
                values[i][4] = doneEffect[i].diff;
                valid[i][4] = doneEffect[i].valid;
            }
        }
        for (int i : sortedRows(names, values, valid, compSortCol, compSortAsc)) {
            CohortStats cs = job.stats.get(i);
            resultsTable.add(cell(cs.config.label, Color.WHITE));
            resultsTable.add(cell(String.format(Locale.ROOT, "%.1f%%", pct(cs.completed, cs.runs)), NEUTRAL));
            resultsTable.add(cell(String.format(Locale.ROOT, "%.1f", cs.finalHp.mean()), NEUTRAL));
            if (i == 0) {
                resultsTable.add(cell("-", NEUTRAL));
                resultsTable.add(cell("-", NEUTRAL));
            } else {
                resultsTable.add(effectLabel(hpEffect[i], 1.0, "", true));
                resultsTable.add(effectLabel(doneEffect[i], 100.0, "%", true));
            }
            resultsTable.add(cell(String.format(Locale.ROOT, "%.1f", cs.turns.mean()), NEUTRAL));
            final int cohort = i;
            TextButton view = new TextButton("View worst", game.theme.button);
            view.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    openRuns(cohort, 0, "Worst runs: " + job.stats.get(cohort).config.label);
                }
            });
            resultsTable.add(view).height(32f).width(110f);
            resultsTable.row();
        }
    }

    /** Mean of (cohort - baseline) over runs that used the same seed. */
    private Effect pairedEffect(int baseline, int cohort, boolean completion) {
        List<SimulationJob.RunSummary> a = job.summaries.get(baseline);
        List<SimulationJob.RunSummary> b = job.summaries.get(cohort);
        int n = Math.min(a.size(), b.size());
        io.github.starterproject.sim.Acc diffs = new io.github.starterproject.sim.Acc();
        for (int i = 0; i < n; i++) {
            double x = completion ? (b.get(i).completed ? 1 : 0) : b.get(i).finalHp;
            double y = completion ? (a.get(i).completed ? 1 : 0) : a.get(i).finalHp;
            diffs.add(x - y);
        }
        if (n < 2) {
            return new Effect(0, 0, n, n, false);
        }
        return new Effect(diffs.mean(), diffs.stdErr(), n, n, true);
    }

    /** "+1.23 +/- 0.40" colored by whether the difference is real and which way is good. */
    private Label effectLabel(Effect e, double scale, String suffix, boolean higherIsBetter) {
        if (!e.valid) {
            return cell("n/a", NEUTRAL);
        }
        String text = String.format(Locale.ROOT, "%+.2f%s +/- %.2f", e.diff * scale, suffix, e.ci95() * scale);
        Color color = NEUTRAL;
        if (e.significant()) {
            boolean good = (e.diff > 0) == higherIsBetter;
            color = good ? GOOD : BAD;
        }
        return cell(text, color);
    }

    private double pct(long part, long total) {
        return total == 0 ? 0 : 100.0 * part / total;
    }

    // ---------------------------------------------------------------- opening runs in the book

    private void addViewWorstButton(String text, final int cohort, final long mask, int unused) {
        TextButton view = new TextButton(text, game.theme.button);
        view.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                openRuns(cohort, mask, "Worst runs: " + job.stats.get(cohort).config.label);
            }
        });
        resultsTable.add(view).colspan(8).left().height(32f).width(220f).row();
    }

    private void addViewCardButton(final int cohort, final String card) {
        TextButton view = new TextButton("View runs", game.theme.button);
        view.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                openRuns(cohort, SimulationJob.maskFor(card), "Worst runs that picked " + card);
            }
        });
        resultsTable.add(view).height(32f).width(110f);
    }

    /** Replays the worst runs (defeats first, then lowest final HP) that picked every card in {@code mask}, in the history book. */
    private void openRuns(int cohort, long mask, String heading) {
        List<SimulationJob.RunSummary> matching = new ArrayList<>();
        for (SimulationJob.RunSummary run : job.summaries.get(cohort)) {
            if ((run.pickedMask & mask) == mask) matching.add(run);
        }
        if (matching.isEmpty()) {
            statusLabel.setText("No runs matched that filter.");
            return;
        }
        Collections.sort(matching, new Comparator<SimulationJob.RunSummary>() {
            @Override
            public int compare(SimulationJob.RunSummary a, SimulationJob.RunSummary b) {
                if (a.completed != b.completed) return a.completed ? 1 : -1;
                return Integer.compare(a.finalHp, b.finalHp);
            }
        });
        List<SimulationJob.RunSummary> sample = matching.subList(0, Math.min(VIEW_COUNT, matching.size()));
        List<RunRecord> records = job.replay(cohort, new ArrayList<>(sample));
        game.screenStack.push(new RunHistoryScreen(game, records, heading));
    }

    // ---------------------------------------------------------------- Screen

    private void close() {
        if (job != null) job.cancel();
        game.screenStack.pop();
        dispose();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);

        if (job != null && !job.isDone()) {
            job.step(12);
            updateProgress();
            refreshTimer += delta;
            if (refreshTimer > 0.5f) {
                refreshTimer = 0f;
                renderResults();
            }
        } else if (job != null && !finishedHandled) {
            finishedHandled = true;
            updateProgress();
            renderResults();
            runButton.setDisabled(false);
            cancelButton.setDisabled(true);
        }

        stage.act(delta);
        stage.draw();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) && stage.getKeyboardFocus() == null) {
            close();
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
    }
}
