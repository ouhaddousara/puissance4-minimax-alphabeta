package adv;

import java.util.*;

public abstract class GameSearch {

    public static final boolean DEBUG = false;

    /*
     * Note: the abstract Position also needs to be
     *       subclassed to write a new game program.
     */
    /*
     * Note: the abstract class Move also needs to be subclassed.
     */

    public static boolean PROGRAM = false;
    public static boolean HUMAN = true;

    /**
     *  Notes:  PROGRAM false -1,  HUMAN true 1
     */

    /** Strategies de recherche disponibles. */
    public static final int MINIMAX = 0;      // Minimax pur, sans elagage
    public static final int ALPHA_BETA = 1;   // Minimax avec elagage alpha-beta

    protected static final float INFINI = 1000000.0f;

    /** Complexite du jeu : profondeur maximale de recherche (en plis). */
    protected int maxDepth = 4;
    /** Strategie utilisee par alphaBeta(...) */
    protected int strategy = ALPHA_BETA;
    /** Nombre de noeuds visites par la derniere recherche (pour comparer les strategies). */
    protected long nodesVisited = 0;

    // etat interne de la recherche en cours
    private Position bestMove = null;
    private int rootDepth = 0;

    public int getMaxDepth() { return maxDepth; }
    public void setMaxDepth(int d) { this.maxDepth = d; }
    public int getStrategy() { return strategy; }
    public void setStrategy(int s) { this.strategy = s; }
    public long getNodesVisited() { return nodesVisited; }

    /*
     * Abstract methods:
     */

    public abstract boolean drawnPosition(Position p);
    public abstract boolean wonPosition(Position p, boolean player);
    public abstract float positionEvaluation(Position p, boolean player);
    public abstract void printPosition(Position p);
    public abstract Position [] possibleMoves(Position p, boolean player);
    public abstract Position makeMove(Position p, boolean player, Move move);
    public abstract boolean reachedMaxDepth(Position p, int depth);
    public abstract Move createMove();

    /**
     * Permet a un jeu de favoriser les victoires rapides / retarder les defaites
     * (par defaut : valeur inchangee).
     */
    protected float adjustForDepth(float value, int depth) {
        return value;
    }

    /*
     * Search utility methods:
     */

    /**
     * Lance la recherche pour 'player' (qui joue le role de MAX).
     * Retourne un Vector : element 0 = valeur (Float), element 1 = meilleure position suivante.
     */
    public Vector<Object> alphaBeta(int depth, Position p, boolean player) {
        nodesVisited = 0;
        rootDepth = depth;
        bestMove = null;
        float value = max_Value(depth, p, player, -INFINI, INFINI);
        Vector<Object> v = new Vector<Object>(2);
        v.addElement(Float.valueOf(value));
        v.addElement(bestMove);
        return v;
    }

    private float leafValue(Position p, boolean player, int depth) {
        return adjustForDepth(positionEvaluation(p, player), depth);
    }

    /**
     * Noeud MAX (diapositive 19). 'player' est le joueur MAX de la racine.
     * alpha : meilleure valeur garantie pour MAX le long du chemin,
     * beta  : meilleure valeur garantie pour MIN le long du chemin.
     */
    protected float max_Value(int depth, Position p, boolean player, float alpha, float beta) {
        nodesVisited++;
        if (reachedMaxDepth(p, depth)) {
            return leafValue(p, player, depth);
        }
        Position [] moves = possibleMoves(p, player);
        if (moves == null || moves.length == 0) {
            return leafValue(p, player, depth);
        }
        float v = -INFINI;
        for (int i = 0; i < moves.length; i++) {
            float m = min_Value(depth + 1, moves[i], player, alpha, beta);
            if (m > v) {
                v = m;
                if (depth == rootDepth) bestMove = moves[i];
            }
            if (strategy == ALPHA_BETA) {
                if (v >= beta) return v;          // coupure beta
                alpha = Math.max(alpha, v);
            }
        }
        return v;
    }

    /** Noeud MIN (diapositive 19) : c'est l'adversaire (!player) qui joue. */
    protected float min_Value(int depth, Position p, boolean player, float alpha, float beta) {
        nodesVisited++;
        if (reachedMaxDepth(p, depth)) {
            return leafValue(p, player, depth);
        }
        Position [] moves = possibleMoves(p, !player);
        if (moves == null || moves.length == 0) {
            return leafValue(p, player, depth);
        }
        float v = INFINI;
        for (int i = 0; i < moves.length; i++) {
            v = Math.min(v, max_Value(depth + 1, moves[i], player, alpha, beta));
            if (strategy == ALPHA_BETA) {
                if (v <= alpha) return v;         // coupure alpha
                beta = Math.min(beta, v);
            }
        }
        return v;
    }

    /** Version console (comme dans le code du cours). */
    public void playGame(Position startingPosition, boolean humanPlayFirst) {
        if (humanPlayFirst == false) {
            Vector<Object> v = alphaBeta(0, startingPosition, PROGRAM);
            startingPosition = (Position) v.elementAt(1);
        }
        while (true) {
            printPosition(startingPosition);
            if (wonPosition(startingPosition, PROGRAM)) {
                System.out.println("Program won");
                break;
            }
            if (wonPosition(startingPosition, HUMAN)) {
                System.out.println("Human won");
                break;
            }
            if (drawnPosition(startingPosition)) {
                System.out.println("Drawn game");
                break;
            }
            Position next = null;
            while (next == null) {
                System.out.print("\nYour move:");
                Move move = createMove();
                try {
                    next = makeMove(startingPosition, HUMAN, move);
                } catch (CoupInterditException e) {
                    System.out.println("Coup refuse : " + e.getMessage());
                }
            }
            startingPosition = next;

            printPosition(startingPosition);
            if (wonPosition(startingPosition, HUMAN)) {
                System.out.println("Human won");
                break;
            }
            if (drawnPosition(startingPosition)) {
                System.out.println("Drawn game");
                break;
            }

            Vector<Object> v = alphaBeta(0, startingPosition, PROGRAM);
            startingPosition = (Position) v.elementAt(1);
            if (startingPosition == null) {
                System.out.println("Drawn game");
                break;
            }
        }
    }
}
