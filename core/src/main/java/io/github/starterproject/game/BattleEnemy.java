package io.github.starterproject.game;

public class BattleEnemy {
    public int currentHP = 30;
    public int maxHP = 30;
    /** Damage dealt to the player at the end of each player turn (before block). */
    public int attackDamage = 6;
    public int currentBlock = 0;
    public int vulnerable = 0;
    public int weak = 0;

    /** An enemy for the given act (1-based): later acts have more health and hit harder. */
    public static BattleEnemy forAct(int act) {
        BattleEnemy enemy = new BattleEnemy();
        enemy.maxHP = 30 + 15 * (act - 1);
        enemy.currentHP = enemy.maxHP;
        enemy.attackDamage = 6 + 2 * (act - 1);
        return enemy;
    }

    public void applyVulnerable(int amount) {
        vulnerable += amount;
    }

    public void applyWeak(int amount) {
        weak += amount;
    }
}
