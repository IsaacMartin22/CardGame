package io.github.starterproject.game.status;

public class Rattle extends Status {
    public Rattle(int quantity) {
        this.name = "Rattle";
        this.description = "Take damage whenever you play an attack.";
        this.quantity = quantity;
        this.texturePath = "status/rattle.png";
    }
}
