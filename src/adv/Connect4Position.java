package adv;

/**
 * Etat de la grille 7 colonnes x 6 lignes.
 * board[ligne * COLS + colonne], la ligne 0 est en haut, la ligne 5 en bas.
 * HUMAN (1) = joueur 1, PROGRAM (-1) = joueur 2 / machine (meme convention
 * que TicTacToePosition).
 */
public class Connect4Position extends Position {
    final static public int BLANK = 0;
    final static public int HUMAN = 1;
    final static public int PROGRAM = -1;

    final static public int ROWS = 6;
    final static public int COLS = 7;
    final static public int PIONS_PAR_JOUEUR = 21;

    int[] board = new int[ROWS * COLS];

    /** Dernier pion pose (-1 si aucun) : sert a retrouver le coup choisi par la recherche. */
    int lastColumn = -1;
    int lastRow = -1;

    public int get(int row, int col) {
        return board[row * COLS + col];
    }

    /** Ligne ou tomberait un pion dans la colonne, ou -1 si elle est pleine. */
    public int nextFreeRow(int col) {
        for (int r = ROWS - 1; r >= 0; r--) {
            if (board[r * COLS + col] == BLANK) return r;
        }
        return -1;
    }

    public int count(int who) {
        int n = 0;
        for (int i = 0; i < board.length; i++) if (board[i] == who) n++;
        return n;
    }

    public int getLastColumn() {
        return lastColumn;
    }

    public Connect4Position copy() {
        Connect4Position c = new Connect4Position();
        System.arraycopy(board, 0, c.board, 0, board.length);
        c.lastColumn = lastColumn;
        c.lastRow = lastRow;
        return c;
    }

    public String toString() {
        StringBuffer sb = new StringBuffer("[");
        for (int i = 0; i < board.length; i++) {
            sb.append("" + board[i] + ",");
        }
        sb.append("]");
        return sb.toString();
    }
}
