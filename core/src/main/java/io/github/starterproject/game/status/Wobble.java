package io.github.starterproject.game.status;

public class Wobble extends Status {
    public Wobble(int quantity) {
        this.name = "Wobble";
        this.description = "Next turn you start with less energy. Fades at the end of the turn.";
        this.quantity = quantity;
        this.texturePath = "status/wobble.png";
    }
}
