package adv;

import java.util.*;

/**
 * Regles du Puissance 4 + fonction d'evaluation, sur le modele de TicTacToe.
 */
public class Connect4 extends GameSearch {

    public static final float WIN = 100000.0f;

    /** Ordre d'exploration des colonnes : le centre d'abord (meilleur elagage). */
    private static final int[] ORDRE = {3, 2, 4, 1, 5, 0, 6};

    /** Les 69 fenetres de 4 cases alignees (horizontales, verticales, diagonales). */
    private static final int[][] WINDOWS;

    static {
        List<int[]> l = new ArrayList<int[]>();
        int R = Connect4Position.ROWS, C = Connect4Position.COLS;
        for (int r = 0; r < R; r++) {
            for (int c = 0; c < C; c++) {
                if (c + 3 < C) l.add(fenetre(r, c, 0, 1));
                if (r + 3 < R) l.add(fenetre(r, c, 1, 0));
                if (r + 3 < R && c + 3 < C) l.add(fenetre(r, c, 1, 1));
                if (r - 3 >= 0 && c + 3 < C) l.add(fenetre(r, c, -1, 1));
            }
        }
        WINDOWS = l.toArray(new int[0][]);
    }

    private static int[] fenetre(int r, int c, int dr, int dc) {
        int[] w = new int[4];
        for (int i = 0; i < 4; i++) w[i] = (r + i * dr) * Connect4Position.COLS + (c + i * dc);
        return w;
    }

    private static int valeur(boolean player) {
        return player ? Connect4Position.HUMAN : Connect4Position.PROGRAM;
    }

    public boolean drawnPosition(Position p) {
        Connect4Position pos = (Connect4Position) p;
        for (int c = 0; c < Connect4Position.COLS; c++) {
            if (pos.board[c] == Connect4Position.BLANK) return false;   // ligne du haut
        }
        return true;
    }

    public boolean wonPosition(Position p, boolean player) {
        return ligneGagnante(p, player) != null;
    }

    /** Retourne les 4 indices (ligne*7+colonne) de l'alignement gagnant, ou null. */
    public int[] ligneGagnante(Position p, boolean player) {
        Connect4Position pos = (Connect4Position) p;
        int b = valeur(player);
        for (int i = 0; i < WINDOWS.length; i++) {
            int[] w = WINDOWS[i];
            if (pos.board[w[0]] == b && pos.board[w[1]] == b
                    && pos.board[w[2]] == b && pos.board[w[3]] == b) {
                return w;
            }
        }
        return null;
    }

    /**
     * Evaluation du point de vue de 'player' (comme dans le cours : lignes
     * "ouvertes" pour soi moins lignes ouvertes pour l'adversaire, ponderees,
     * plus un bonus pour la colonne centrale).
     */
    public float positionEvaluation(Position p, boolean player) {
        Connect4Position pos = (Connect4Position) p;
        int me = valeur(player), opp = -me;
        float score = 0;
        for (int i = 0; i < WINDOWS.length; i++) {
            int[] w = WINDOWS[i];
            int mine = 0, theirs = 0;
            for (int k = 0; k < 4; k++) {
                int b = pos.board[w[k]];
                if (b == me) mine++;
                else if (b == opp) theirs++;
            }
            if (mine == 4) return WIN;
            if (theirs == 4) return -WIN;
            if (theirs == 0) {
                if (mine == 3) score += 5;
                else if (mine == 2) score += 2;
            } else if (mine == 0) {
                if (theirs == 3) score -= 5;
                else if (theirs == 2) score -= 2;
            }
        }
        for (int r = 0; r < Connect4Position.ROWS; r++) {
            int b = pos.board[r * Connect4Position.COLS + 3];
            if (b == me) score += 3;
            else if (b == opp) score -= 3;
        }
        return score;
    }

    /** Une victoire rapide vaut plus qu'une victoire lointaine. */
    protected float adjustForDepth(float value, int depth) {
        if (value >= WIN) return value - depth;
        if (value <= -WIN) return value + depth;
        return value;
    }

    public void printPosition(Position p) {
        System.out.println("Board position:");
        Connect4Position pos = (Connect4Position) p;
        for (int r = 0; r < Connect4Position.ROWS; r++) {
            StringBuffer sb = new StringBuffer();
            for (int c = 0; c < Connect4Position.COLS; c++) {
                int b = pos.get(r, c);
                if (b == Connect4Position.HUMAN) sb.append("H");
                else if (b == Connect4Position.PROGRAM) sb.append("P");
                else sb.append("0");
            }
            System.out.println(sb);
        }
        System.out.println("1234567");
    }

    public Position [] possibleMoves(Position p, boolean player) {
        Connect4Position pos = (Connect4Position) p;
        int b = valeur(player);
        Position [] tmp = new Position[Connect4Position.COLS];
        int count = 0;
        for (int k = 0; k < ORDRE.length; k++) {
            int c = ORDRE[k];
            int r = pos.nextFreeRow(c);
            if (r < 0) continue;
            Connect4Position pos2 = pos.copy();
            pos2.board[r * Connect4Position.COLS + c] = b;
            pos2.lastColumn = c;
            pos2.lastRow = r;
            tmp[count++] = pos2;
        }
        return Arrays.copyOf(tmp, count);
    }

    /**
     * Joue un coup. Refuse (CoupInterditException) un positionnement non autorise.
     */
    public Position makeMove(Position p, boolean player, Move move) {
        Connect4Move m = (Connect4Move) move;
        Connect4Position pos = (Connect4Position) p;
        if (m.column < 0 || m.column >= Connect4Position.COLS) {
            throw new CoupInterditException("Colonne invalide : choisissez un numero entre 1 et "
                    + Connect4Position.COLS + ".");
        }
        int r = pos.nextFreeRow(m.column);
        if (r < 0) {
            throw new CoupInterditException("La colonne " + (m.column + 1) + " est pleine.");
        }
        if (pos.count(valeur(player)) >= Connect4Position.PIONS_PAR_JOUEUR) {
            throw new CoupInterditException("Ce joueur n'a plus de pions.");
        }
        Connect4Position pos2 = pos.copy();
        pos2.board[r * Connect4Position.COLS + m.column] = valeur(player);
        pos2.lastColumn = m.column;
        pos2.lastRow = r;
        return pos2;
    }

    public boolean reachedMaxDepth(Position p, int depth) {
        if (depth >= maxDepth) return true;
        if (wonPosition(p, false)) return true;
        if (wonPosition(p, true)) return true;
        return drawnPosition(p);
    }

    private static Scanner console;

    /** Saisie console : numero de colonne de 1 a 7. */
    public Move createMove() {
        if (console == null) console = new Scanner(System.in);
        int col = -1;
        try {
            col = Integer.parseInt(console.nextLine().trim()) - 1;
        } catch (Exception e) {
            // reste a -1 : makeMove refusera le coup
        }
        return new Connect4Move(col);
    }

    static public void main(String [] args) {
        Connect4 c4 = new Connect4();
        c4.playGame(new Connect4Position(), true);
    }
}
