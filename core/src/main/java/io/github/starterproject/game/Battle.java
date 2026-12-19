package io.github.starterproject.game;

import io.github.starterproject.cards.Card;
import io.github.starterproject.cards.CardType;
import io.github.starterproject.cards.Defend;
import io.github.starterproject.cards.Quickstep;
import io.github.starterproject.cards.Search;
import io.github.starterproject.cards.Shelter;
import io.github.starterproject.cards.Skewer;
import io.github.starterproject.cards.Strike;
import io.github.starterproject.cards.StatCard;
import io.github.starterproject.cards.Dynamite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Battle {
    /** Energy the player gets at the start of every turn. */
    public static final int ENERGY_PER_TURN = 3;

    private TheGameClass game;
    private BattleEnemy enemy;
    private final Hand hand;
    private final List<Card> drawPile;
    private final List<Card> discardPile;
    private final List<Card> exhaustPile;

    private final java.util.Random random;
    private int energy = ENERGY_PER_TURN;
    private Turn turn;
    private int lastCardsDrawn;

    // Player statuses (last for this battle only).
    private int wobble;
    private int slippery;
    private int rattle;

    public Battle(TheGameClass game, BattleEnemy enemy) {
        this.game = game;
        this.random = game.runRandom.stream("battle", game.level.number, game.currentNodeIndex);
        game.player.currentEvade = 0;
        this.enemy = enemy;
        this.hand = new Hand();
        this.drawPile = new ArrayList<>();
        this.discardPile = new ArrayList<>();
        this.exhaustPile = new ArrayList<>();
        this.turn = Turn.PLAYER;
    }

    public void initializePiles(Deck deck) {
        hand.clear();
        drawPile.clear();
        discardPile.clear();
        exhaustPile.clear();

        if (deck != null && deck.getCards() != null) {
            drawPile.addAll(deck.getCards());
            Collections.shuffle(drawPile, random);
        }
    }

    public int drawCards(int amount) {
        int drawn = 0;
        for (int i = 0; i < amount; i++) {
            if (hand.isFull()) {
                break;
            }

            if (drawPile.isEmpty() && !discardPile.isEmpty()) {
                drawPile.addAll(discardPile);
                discardPile.clear();
                Collections.shuffle(drawPile, random);
            }

            if (drawPile.isEmpty()) {
                break;
            }

            Card card = drawPile.remove(drawPile.size() - 1);
            if (hand.addCard(card)) {
                drawn++;
            }
        }

        lastCardsDrawn = drawn;
        return drawn;
    }

    public boolean playCardFromHand(int handIndex) {
        lastCardsDrawn = 0;
        Card card = hand.getCard(handIndex);
        if (!canPlay(card)) {
            return false;
        }

        boolean played = false;
        boolean discardedAlready = false;
        if (card instanceof Strike) {
            applyRattle();
            enemy.currentHP = Math.max(0, enemy.currentHP - 6 * game.player.getVelocity());
            played = true;
        }
        else if (card instanceof Skewer) {
            applyRattle();
            enemy.currentHP = Math.max(0, enemy.currentHP - 9 * game.player.getVelocity());
            played = true;
        }
        else if (card instanceof Defend) {
            gainEvade(5);
            played = true;
        }
        else if (card instanceof Shelter) {
            gainEvade(8);
            played = true;
        }
        else if (card instanceof Search) {
            // The card leaves the hand before drawing so it doesn't take up a hand slot.
            energy -= card.getCost();
            discardCardFromHand(handIndex);
            discardedAlready = true;
            drawCards(3);
            played = true;
        }
        else if (card instanceof StatCard) {
            StatCard stat = (StatCard) card;
            int velocity = game.player.getVelocity();
            if (stat.attack > 0) {
                applyRattle();
                enemy.currentHP = Math.max(0, enemy.currentHP - stat.attack * velocity);
            }
            if (stat.evade > 0) {
                gainEvade(stat.evade);
            } else if (stat.evade < 0) {
                game.player.currentEvade = Math.max(0, game.player.currentEvade + stat.evade);
            }
            if (stat.velocity != 0) {
                game.player.setVelocity(velocity + stat.velocity);
            }
            wobble += stat.wobble;
            slippery += stat.slippery;
            rattle += stat.rattle;
            energy -= card.getCost();
            discardCardFromHand(handIndex);
            discardedAlready = true;
            if (stat.draw > 0) {
                drawCards(stat.draw);
            }
            played = true;
        }
        else if (card instanceof Dynamite) {
            game.player.currentHP -= 10;
            played = true;
        }
        else if (card instanceof Quickstep) {
            game.player.setVelocity(game.player.getVelocity() + 1);
            played = true;
        }
        else {
            switch (card.getType()) {
                case ATTACK:
                    applyRattle();
                    enemy.currentHP = Math.max(0, enemy.currentHP - 30 * game.player.getVelocity());
                    played = true;
                    break;
                case SKILL:
                    gainEvade(5);
                    played = true;
                    break;
                case POWER:
                    played = false;
                    break;
            }
        }

        if (played && !discardedAlready) {
            energy -= card.getCost();
            discardCardFromHand(handIndex);
        }

        return played;
    }

    /** Evade from cards is reduced by Slippery (never below 0). */
    private void gainEvade(int amount) {
        game.player.currentEvade += Math.max(0, amount - slippery);
    }

    /** Playing an attack hurts the player while Rattled; this ignores evade. */
    private void applyRattle() {
        if (rattle > 0) {
            game.player.currentHP -= rattle;
        }
    }

    public int getWobble() {
        return wobble;
    }

    public int getSlippery() {
        return slippery;
    }

    public int getRattle() {
        return rattle;
    }

    public Card discardCardFromHand(int handIndex) {
        Card card = hand.removeCard(handIndex);
        if (card != null) {
            discardPile.add(card);
        }
        return card;
    }

    public Card exhaustCardFromHand(int handIndex) {
        Card card = hand.removeCard(handIndex);
        if (card != null) {
            exhaustPile.add(card);
        }
        return card;
    }

    public void discardHand() {
        while (!hand.isEmpty()) {
            Card card = hand.removeCard(0);
            if (card != null) {
                discardPile.add(card);
            }
        }
    }

    public int endPlayerTurn() {
        discardHand();
        turn = Turn.ENEMY;

        if (slippery > 0) {
            slippery--;
        }

        int incomingDamage = enemy.attackDamage;
        int blocked = Math.min(game.player.currentEvade, incomingDamage);
        game.player.currentEvade -= blocked;
        incomingDamage -= blocked;
        game.player.currentHP -= incomingDamage;
        game.player.currentEvade = 0;
        return incomingDamage;
    }

    public int endEnemyTurn() {
        turn = Turn.PLAYER;
        energy = Math.max(0, ENERGY_PER_TURN - wobble);
        wobble = 0; // Wobble only costs energy on the turn right after it was gained.
        game.player.currentEvade = 0;
        return drawCards(Hand.HAND_LIMIT);
    }

    public int getEnergy() {
        return energy;
    }

    /** True if the player has the energy, and the evade/velocity the card needs, to play it right now. */
    public boolean canPlay(Card card) {
        return card != null && card.getCost() <= energy
            && card.isPlayable(game.player.currentEvade, game.player.getVelocity());
    }

    public Turn getTurn() {
        return turn;
    }

    public int getLastCardsDrawn() {
        return lastCardsDrawn;
    }

    public Hand getHand() {
        return hand;
    }

    public List<Card> getDrawPile() {
        return Collections.unmodifiableList(drawPile);
    }

    public List<Card> getDiscardPile() {
        return Collections.unmodifiableList(discardPile);
    }

    public List<Card> getExhaustPile() {
        return Collections.unmodifiableList(exhaustPile);
    }

    public BattleResult getBattleResult() {
        if (game.player.currentHP <= 0) {
            return BattleResult.DEFEAT;
        }
        else if (enemy.currentHP <= 0) {
            return BattleResult.VICTORY;
        }
        return BattleResult.ONGOING;
    }

    public int getEnemyHealth() {
        return enemy.currentHP;
    }

    public int getEnemyMaxHealth() {
        return enemy.maxHP;
    }

    public int getEnemyEvade() {
        return enemy.currentEvade;
    }

    public BattleEnemy getEnemy() {
        return enemy;
    }

    public int getPlayerHealth() {
        return game.player.currentHP;
    }

    public int getPlayerMaxHealth() {
        return game.player.maxHP;
    }

    public int getPlayerEvade() {
        return game.player.currentEvade;
    }

    public int getPlayerVelocity() {
        return game.player.getVelocity();
    }

    public enum BattleResult {
        VICTORY,
        DEFEAT,
        ONGOING
    }

    public enum Turn {
        PLAYER,
        ENEMY
    }
}
