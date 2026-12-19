package io.github.starterproject.sim;

import io.github.starterproject.cards.Card;
import io.github.starterproject.cards.StatCard;
import io.github.starterproject.game.Battle;
import io.github.starterproject.game.BattleEnemy;
import io.github.starterproject.game.CardRewards;
import io.github.starterproject.game.Deck;
import io.github.starterproject.game.Hand;
import io.github.starterproject.game.Player;
import io.github.starterproject.game.RunInfo;
import io.github.starterproject.game.RunRandom;
import io.github.starterproject.game.RunRecord;
import io.github.starterproject.game.TheGameClass;
import io.github.starterproject.map.Level;
import io.github.starterproject.map.MapNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Plays a whole run with no UI, using the real {@link Battle} rules, the run's seeded randomness and a bot.
 * The same seed + cohort + bot always produces the same run, so a run found in the statistics can be replayed
 * with full history logging ({@code record = true}) and opened in the Run History book.
 */
public final class RunSimulator {
    private static final int MAX_PLAYS_PER_TURN = 60;
    private static final int MAX_TURNS_PER_BATTLE = 200;
    private static final Map<String, Integer> STARTING_COUNTS = countCards(new Deck().getCards());
    private static final List<String> GREEDY_ORDER = Arrays.asList(
        "Search", "Quickstep", "Skewer", "Strike", "Shelter", "Defend");

    private RunSimulator() {}

    public static class BattleResult {
        /** Which fight of the run this was (0 = first), across all acts. */
        public int ordinal;
        public boolean won;
        public int hpLost;
        public int turns;
        /** Copies of each reward-pool card added to the deck beyond the starting deck, by pool index. */
        public int[] pickedCopies = new int[CardRewards.POOL_NAMES.size()];
    }

    public static class RewardResult {
        public int ordinal;
        public List<String> offered = new ArrayList<>();
        /** Null when the reward was skipped. */
        public String picked;
    }

    public static class Result {
        public boolean completed;
        public int finalHp;
        public int battlesWon;
        public int turns;
        public long pickedMask;
        public final List<BattleResult> battles = new ArrayList<>();
        public final List<RewardResult> rewards = new ArrayList<>();
        public RunRecord record;
    }

    public static Result simulate(long seed, CohortConfig cohort, BotStyle bot, boolean record) {
        TheGameClass game = new TheGameClass();
        game.simulated = true;
        game.runRandom = new RunRandom(seed);
        game.player = new Player();
        game.deck = new Deck();
        game.level = new Level(game.runRandom.stream("level", 1));
        game.runInfo = new RunInfo();
        Random botRandom = game.runRandom.stream("bot");

        Result result = new Result();
        if (record) {
            RunRecord run = new RunRecord();
            run.id = java.util.UUID.randomUUID().toString();
            run.seed = game.runRandom.code();
            run.character = game.player.character.name();
            run.simulated = true;
            run.startedAt = System.currentTimeMillis();
            game.runRecord = run;
            result.record = run;
        }

        boolean dead = false;
        for (int act = 1; act <= Level.MAX_ACTS && !dead; act++) {
            if (act > 1) {
                game.advanceAct();
            }
            dead = playAct(game, cohort, bot, botRandom, result);
        }

        result.finalHp = dead ? 0 : Math.max(0, game.player.currentHP);
        result.completed = !dead;
        if (result.record != null) {
            result.record.outcome = dead ? RunRecord.DEFEAT : RunRecord.COMPLETED;
            result.record.endedAt = System.currentTimeMillis();
        }
        return result;
    }

    /** Plays every node of the current act in order. Returns true if the player died. */
    private static boolean playAct(TheGameClass game, CohortConfig cohort, BotStyle bot, Random botRandom, Result result) {
        boolean dead = false;
        List<MapNode> nodes = game.level.nodes;
        for (int index = nodes.size() - 1; index >= 0 && !dead; index--) {
            MapNode node = nodes.get(index);
            game.currentNodeIndex = index;
            List<String> available = new ArrayList<>();
            available.add(node.describe());
            game.logEvent("MAP", "Chose next location", available, node.describe());
            node.visited = true;

            switch (node.getNodeType()) {
                case ENEMY:
                case ELITE:
                case BOSS: {
                    boolean won = fight(game, node, bot, botRandom, result);
                    if (!won) {
                        dead = true;
                        break;
                    }
                    claimRewards(game, cohort, botRandom, result, index);
                    break;
                }
                case CAMPFIRE: logNode(game, "Campfire", "Continue"); break;
                case MERCHANT: logNode(game, "Merchant", "Continue"); break;
                case TREASURE: logNode(game, "Treasure", "Resume"); break;
                case EVENT: logNode(game, "Event", "Resume"); break;
                case ANCIENT: logNode(game, "Ancient", "Move On"); break;
            }
        }

        return dead;
    }

    private static void logNode(TheGameClass game, String title, String button) {
        game.logEvent("NODE", title, java.util.Collections.singletonList(button), button);
    }

    /** Returns true if the player won the fight. */
    private static boolean fight(TheGameClass game, MapNode node, BotStyle bot, Random botRandom, Result result) {
        BattleResult stats = new BattleResult();
        stats.ordinal = result.battles.size();
        stats.pickedCopies = pickedCopies(game.deck.getCards());
        int hpBefore = game.player.currentHP;

        Battle battle = new Battle(game, BattleEnemy.forAct(game.level.number));
        battle.initializePiles(game.deck);
        battle.drawCards(Hand.HAND_LIMIT);
        game.logEvent("BATTLE", "Battle started (" + node.getNodeType() + ")");

        int turns = 0;
        Battle.BattleResult outcome = battle.getBattleResult();
        while (outcome == Battle.BattleResult.ONGOING && turns < MAX_TURNS_PER_BATTLE) {
            int plays = 0;
            while (outcome == Battle.BattleResult.ONGOING && plays < MAX_PLAYS_PER_TURN) {
                List<Card> hand = battle.getHand().getCards();
                int choice = choosePlay(bot, hand, battle, botRandom);
                if (choice < 0) {
                    break;
                }
                List<String> options = handNames(hand);
                options.add("End turn");
                String cardName = hand.get(choice).getName();
                if (!battle.playCardFromHand(choice)) {
                    break;
                }
                plays++;
                game.logEvent("PLAY", "Turn action", options, cardName);
                outcome = battle.getBattleResult();
            }
            if (outcome != Battle.BattleResult.ONGOING) {
                break;
            }
            List<String> options = handNames(battle.getHand().getCards());
            options.add("End turn");
            game.logEvent("PLAY", "Turn action", options, "End turn");
            battle.endPlayerTurn();
            turns++;
            outcome = battle.getBattleResult();
            if (outcome == Battle.BattleResult.ONGOING) {
                battle.endEnemyTurn();
            }
        }

        boolean won = outcome == Battle.BattleResult.VICTORY;
        stats.won = won;
        stats.turns = turns;
        stats.hpLost = Math.max(0, hpBefore - Math.max(0, game.player.currentHP));
        result.battles.add(stats);
        result.turns += turns;
        if (won) result.battlesWon++;
        game.logEvent("BATTLE", (won ? "Battle won" : "Battle lost")
            + " - HP " + game.player.currentHP + "/" + game.player.maxHP);
        return won;
    }

    private static void claimRewards(TheGameClass game, CohortConfig cohort, Random botRandom, Result result, int nodeIndex) {
        List<String> both = new ArrayList<>(Arrays.asList("Gold", "Card Selection"));
        game.logEvent("REWARD", "Battle reward", both, "Gold");
        game.player.gold += 5;
        game.logEvent("REWARD", "Battle reward", java.util.Collections.singletonList("Card Selection"), "Card Selection");

        List<Card> choices = CardRewards.generateChoices(
            game.runRandom.stream("cardreward", game.level.number, nodeIndex));
        List<String> options = new ArrayList<>();
        for (Card choice : choices) options.add(choice.getName());

        Card picked = null;
        switch (cohort.pick) {
            case RANDOM:
                picked = choices.get(botRandom.nextInt(choices.size()));
                break;
            case FORCED:
                for (Card choice : choices) {
                    if (choice.getName().equals(cohort.forcedCard)) picked = choice;
                }
                break;
            case SKIP:
            default:
                break;
        }

        options.add("Skip");
        game.logEvent("CARD_REWARD", "Card reward", options, picked == null ? "Skip" : picked.getName());
        RewardResult reward = new RewardResult();
        reward.ordinal = result.battles.size() - 1;
        for (Card choice : choices) reward.offered.add(choice.getName());
        if (picked != null) {
            reward.picked = picked.getName();
            game.deck.addCardToDeck(picked);
            int poolIndex = CardRewards.POOL_NAMES.indexOf(reward.picked);
            if (poolIndex >= 0) result.pickedMask |= 1L << poolIndex;
        }
        result.rewards.add(reward);
    }

    private static int choosePlay(BotStyle bot, List<Card> hand, Battle battle, Random random) {
        List<Integer> playable = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (battle.canPlay(hand.get(i))) playable.add(i);
        }
        if (playable.isEmpty()) {
            return -1;
        }
        if (bot == BotStyle.RANDOM) {
            int pick = random.nextInt(playable.size() + 1);
            return pick == playable.size() ? -1 : playable.get(pick);
        }
        int best = -1;
        double bestRank = Double.MAX_VALUE;
        for (int i : playable) {
            double rank = greedyPriority(hand.get(i));
            if (rank < bestRank) {
                bestRank = rank;
                best = i;
            }
        }
        return best;
    }

    /** Lower plays earlier: draw, then velocity boosts, then attacks (efficient first), then block, then anything harmful. */
    private static double greedyPriority(Card card) {
        int named = GREEDY_ORDER.indexOf(card.getName());
        if (named >= 0) {
            return named;
        }
        if (card instanceof StatCard) {
            StatCard s = (StatCard) card;
            double efficiency = Math.min(0.99, 1.0 / (s.cost + 1));
            if (s.draw > 0 && s.attack == 0 && s.evade >= 0 && s.velocity >= 0) return 0.5;
            // Velocity boosts come before attacks (including attack cards that also add velocity), so later plays hit harder.
            if (s.velocity > 0 && s.evade >= 0) return 1.5 + (s.attack > 0 ? 0.1 : 0.0);
            if (s.attack > 0 && s.evade >= 0 && s.velocity >= 0) return 2.0 + (1.0 - Math.min(0.99, s.attack / 20.0)) * 1.5 + efficiency * 0.01;
            if (s.evade > 0 && s.attack == 0 && s.velocity >= 0) return 4.0 + (1.0 - Math.min(0.99, s.evade / 20.0));
            return 8.0; // mixed or costly cards: play only once the useful ones are done
        }
        return 9.0; // unknown cards (e.g. Dynamite) last
    }

    private static List<String> handNames(List<Card> hand) {
        List<String> names = new ArrayList<>();
        for (Card card : hand) names.add(card.getName());
        return names;
    }

    private static Map<String, Integer> countCards(List<Card> cards) {
        Map<String, Integer> counts = new HashMap<>();
        for (Card card : cards) {
            counts.merge(card.getName(), 1, Integer::sum);
        }
        return counts;
    }

    /** Copies of each reward-pool card in the deck beyond what the starting deck contains. */
    private static int[] pickedCopies(List<Card> deck) {
        Map<String, Integer> counts = countCards(deck);
        int[] copies = new int[CardRewards.POOL_NAMES.size()];
        for (int i = 0; i < copies.length; i++) {
            String name = CardRewards.POOL_NAMES.get(i);
            copies[i] = counts.getOrDefault(name, 0) - STARTING_COUNTS.getOrDefault(name, 0);
        }
        return copies;
    }
}
