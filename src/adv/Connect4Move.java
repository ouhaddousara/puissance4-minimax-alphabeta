package adv;

/**
 * Un coup au Puissance 4 : le numero de la colonne (0 a 6) dans laquelle
 * le joueur laisse tomber son pion.
 */
public class Connect4Move extends Move {
    public int column;

    public Connect4Move() {
    }

    public Connect4Move(int column) {
        this.column = column;
    }
}
