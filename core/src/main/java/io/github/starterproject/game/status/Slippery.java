package io.github.starterproject.game.status;

public class Slippery extends Status {
    public Slippery(int quantity) {
        this.name = "Slippery";
        this.description = "Evade gained from cards is reduced.";
        this.quantity = quantity;
        this.texturePath = "status/slippery.png";
    }
}
