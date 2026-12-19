package io.github.starterproject.game;

import io.github.starterproject.cards.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The pool of cards offered after battles and the rule for picking which are offered. Shared by the game and the simulator. */
public final class CardRewards {
    private CardRewards() {}

    /** Names of the cards that can be offered as rewards, in pool order. */
    public static final List<String> POOL_NAMES = buildPoolNames();

    private static List<String> buildPoolNames() {
        List<String> names = new ArrayList<>(Arrays.asList("Skewer", "Shelter", "Search", "Dynamite"));
        names.addAll(StatCards.names());
        return Collections.unmodifiableList(names);
    }

    /** A new card for the given pool name. */
    public static Card create(String name) {
        switch (name) {
            case "Skewer": return new Skewer();
            case "Shelter": return new Shelter();
            case "Search": return new Search();
            case "Dynamite": return new Dynamite();
            default: return StatCards.create(name);
        }
    }

    public static List<Card> generateChoices(Random random) {
        List<String> pool = new ArrayList<>(POOL_NAMES);
        Collections.shuffle(pool, random);

        List<Card> choices = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            choices.add(create(pool.get(i % pool.size())));
        }
        Collections.shuffle(choices, random);
        return choices;
    }
}
