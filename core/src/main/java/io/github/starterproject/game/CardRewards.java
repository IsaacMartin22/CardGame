package io.github.starterproject.game;

import io.github.starterproject.cards.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** The pool of cards offered after battles and the rule for picking which are offered. Shared by the game and the simulator. */
public final class CardRewards {
    private CardRewards() {}

    /** Names of the cards that can be offered as rewards, in pool order. */
    public static final List<String> POOL_NAMES = Collections.unmodifiableList(
        Arrays.asList("Skewer", "Shelter", "Search", "Sunder", "Debilitate"));

    public static List<Card> generateChoices(Random random) {
        List<Supplier<Card>> pool = new ArrayList<>();
        pool.add(Skewer::new);
        pool.add(Shelter::new);
        pool.add(Search::new);
        pool.add(Sunder::new);
        pool.add(Debilitate::new);

        List<Card> choices = new ArrayList<>();
        Collections.shuffle(pool, random);
        for (int i = 0; i < 3; i++) {
            choices.add(pool.get(i % pool.size()).get());
        }
        Collections.shuffle(choices, random);
        return choices;
    }
}
