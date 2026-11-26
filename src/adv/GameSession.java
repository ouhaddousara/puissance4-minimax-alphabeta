package adv;

import java.io.*;
import java.util.*;

/**
 * Une partie en cours : plateau, tour de jeu, reglages (mode, complexite,
 * strategies), aides restantes, sauvegarde / restitution.
 */
public class GameSession {

    public static final int DEUX_JOUEURS = 0;
    public static final int CONTRE_MACHINE = 1;

    public static final int EN_COURS = 0;
    public static final int VICTOIRE_J1 = 1;
    public static final int VICTOIRE_J2 = 2;
    public static final int NUL = 3;

    private final Connect4 jeu = new Connect4();
    private Connect4Position position = new Connect4Position();

    private int mode = CONTRE_MACHINE;
    private boolean joueur1Commence = true;
    /** true = joueur 1 (HUMAN), false = joueur 2 ou machine (PROGRAM). */
    private boolean joueurCourant = GameSearch.HUMAN;
    private int profondeur = 4;
    private int strategieMachine = GameSearch.ALPHA_BETA;
    private int strategieAide = GameSearch.ALPHA_BETA;
    private int aidesMax = 3;
    private final int[] aides = new int[2];
    private int nbCoups = 0;
    private int etat = EN_COURS;
    private long noeudsDerniereRecherche = 0;

    public GameSession() {
        nouvellePartie(CONTRE_MACHINE, true, 4, GameSearch.ALPHA_BETA, GameSearch.ALPHA_BETA, 3);
    }

    public void nouvellePartie(int mode, boolean joueur1Commence, int profondeur,
                               int strategieMachine, int strategieAide, int aidesMax) {
        this.mode = mode;
        this.joueur1Commence = (mode == DEUX_JOUEURS) ? true : joueur1Commence;
        this.profondeur = profondeur;
        this.strategieMachine = strategieMachine;
        this.strategieAide = strategieAide;
        this.aidesMax = aidesMax;
        this.aides[0] = aidesMax;
        this.aides[1] = aidesMax;
        this.position = new Connect4Position();
        this.joueurCourant = this.joueur1Commence ? GameSearch.HUMAN : GameSearch.PROGRAM;
        this.nbCoups = 0;
        this.etat = EN_COURS;
        this.noeudsDerniereRecherche = 0;
    }

    // ---------------------------------------------------------------- accesseurs

    public Connect4Position getPosition() { return position; }
    public int getMode() { return mode; }
    public boolean isJoueur1Commence() { return joueur1Commence; }
    public boolean getJoueurCourant() { return joueurCourant; }
    public int getProfondeur() { return profondeur; }
    public int getStrategieMachine() { return strategieMachine; }
    public int getStrategieAide() { return strategieAide; }
    public int getAidesMax() { return aidesMax; }
    public int getEtat() { return etat; }
    public int getNbCoups() { return nbCoups; }
    public long getNoeudsDerniereRecherche() { return noeudsDerniereRecherche; }
    public Connect4 getJeu() { return jeu; }

    public int getAidesRestantes(boolean joueur) { return aides[joueur ? 0 : 1]; }

    /** Les rouges jouent en premier : le joueur qui commence est rouge. */
    public boolean estRouge(boolean joueur) { return joueur == joueur1Commence; }

    public int pionsRestants(boolean joueur) {
        int v = joueur ? Connect4Position.HUMAN : Connect4Position.PROGRAM;
        return Connect4Position.PIONS_PAR_JOUEUR - position.count(v);
    }

    public boolean tourMachine() {
        return mode == CONTRE_MACHINE && etat == EN_COURS && joueurCourant == GameSearch.PROGRAM;
    }

    public String nomJoueur(boolean joueur) {
        String couleur = estRouge(joueur) ? "Rouge" : "Jaune";
        if (mode == CONTRE_MACHINE) {
            return (joueur ? "Vous" : "Machine") + " (" + couleur + ")";
        }
        return (joueur ? "Joueur 1" : "Joueur 2") + " (" + couleur + ")";
    }

    /** Colonne libre la plus basse : ligne de la case jouee. */
    public int jouer(int col) {
        if (etat != EN_COURS) {
            throw new CoupInterditException("La partie est terminee. Lancez une nouvelle partie.");
        }
        Connect4Position nouvelle = (Connect4Position)
                jeu.makeMove(position, joueurCourant, new Connect4Move(col));
        position = nouvelle;
        nbCoups++;
        if (jeu.wonPosition(position, joueurCourant)) {
            etat = joueurCourant ? VICTOIRE_J1 : VICTOIRE_J2;
        } else if (jeu.drawnPosition(position)) {
            etat = NUL;
        } else {
            joueurCourant = !joueurCourant;
        }
        return position.lastRow;
    }

    /** Alignement gagnant (4 indices) ou null. */
    public int[] ligneGagnante() {
        if (etat == VICTOIRE_J1) return jeu.ligneGagnante(position, GameSearch.HUMAN);
        if (etat == VICTOIRE_J2) return jeu.ligneGagnante(position, GameSearch.PROGRAM);
        return null;
    }

    // ---------------------------------------------------------------- recherche

    /** Colonne choisie par la machine (strategie + complexite choisies). */
    public int calculerCoupMachine() {
        return rechercher(GameSearch.PROGRAM, strategieMachine);
    }

    public void verifierAide() {
        if (etat != EN_COURS) throw new CoupInterditException("La partie est terminee.");
        if (tourMachine()) throw new CoupInterditException("C'est a la machine de jouer.");
        if (getAidesRestantes(joueurCourant) <= 0) {
            throw new CoupInterditException("Vous n'avez plus d'aide pour cette partie.");
        }
    }

    /** Meilleur coup conseille au joueur courant (n'utilise pas encore l'aide). */
    public int calculerAide() {
        verifierAide();
        return rechercher(joueurCourant, strategieAide);
    }

    public void consommerAide() {
        aides[joueurCourant ? 0 : 1]--;
    }

    private int rechercher(boolean joueur, int strategie) {
        synchronized (jeu) {
            jeu.setMaxDepth(profondeur);
            jeu.setStrategy(strategie);
            Vector<Object> v = jeu.alphaBeta(0, position.copy(), joueur);
            noeudsDerniereRecherche = jeu.getNodesVisited();
            Connect4Position best = (Connect4Position) v.elementAt(1);
            if (best == null) throw new CoupInterditException("Aucun coup possible.");
            return best.getLastColumn();
        }
    }

    // ---------------------------------------------------------------- sauvegarde

    public void sauvegarder(File f) throws IOException {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("mode", String.valueOf(mode));
        p.setProperty("joueur1Commence", String.valueOf(joueur1Commence));
        p.setProperty("joueurCourant", String.valueOf(joueurCourant));
        p.setProperty("profondeur", String.valueOf(profondeur));
        p.setProperty("strategieMachine", String.valueOf(strategieMachine));
        p.setProperty("strategieAide", String.valueOf(strategieAide));
        p.setProperty("aidesMax", String.valueOf(aidesMax));
        p.setProperty("aidesJ1", String.valueOf(aides[0]));
        p.setProperty("aidesJ2", String.valueOf(aides[1]));
        p.setProperty("nbCoups", String.valueOf(nbCoups));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < position.board.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(position.board[i]);
        }
        p.setProperty("plateau", sb.toString());
        p.setProperty("dernierCoupColonne", String.valueOf(position.lastColumn));
        p.setProperty("dernierCoupLigne", String.valueOf(position.lastRow));
        OutputStream out = new FileOutputStream(f);
        try {
            p.store(out, "Puissance 4 - partie sauvegardee");
        } finally {
            out.close();
        }
    }

    /** Restitue une partie. Leve IOException avec un message clair si le fichier est invalide. */
    public static GameSession charger(File f) throws IOException {
        Properties p = new Properties();
        InputStream in = new FileInputStream(f);
        try {
            p.load(in);
        } finally {
            in.close();
        }
        try {
            GameSession s = new GameSession();
            s.mode = entier(p, "mode");
            s.joueur1Commence = booleen(p, "joueur1Commence");
            s.joueurCourant = booleen(p, "joueurCourant");
            s.profondeur = entier(p, "profondeur");
            s.strategieMachine = entier(p, "strategieMachine");
            s.strategieAide = entier(p, "strategieAide");
            s.aidesMax = entier(p, "aidesMax");
            s.aides[0] = entier(p, "aidesJ1");
            s.aides[1] = entier(p, "aidesJ2");
            s.nbCoups = entier(p, "nbCoups");

            String[] cases = valeur(p, "plateau").split(",");
            if (cases.length != Connect4Position.ROWS * Connect4Position.COLS) {
                throw new IOException("plateau de taille incorrecte");
            }
            Connect4Position pos = new Connect4Position();
            for (int i = 0; i < cases.length; i++) {
                int v = Integer.parseInt(cases[i].trim());
                if (v != 0 && v != 1 && v != -1) throw new IOException("valeur de case invalide");
                pos.board[i] = v;
            }
            pos.lastColumn = Integer.parseInt(p.getProperty("dernierCoupColonne", "-1"));
            pos.lastRow = Integer.parseInt(p.getProperty("dernierCoupLigne", "-1"));
            s.position = pos;
            s.verifierCoherence();
            return s;
        } catch (NumberFormatException e) {
            throw new IOException("Fichier de partie invalide (valeur numerique incorrecte).");
        } catch (IOException e) {
            throw new IOException("Fichier de partie invalide : " + e.getMessage());
        }
    }

    private static String valeur(Properties p, String k) throws IOException {
        String v = p.getProperty(k);
        if (v == null) throw new IOException("champ manquant '" + k + "'");
        return v;
    }

    private static int entier(Properties p, String k) throws IOException {
        return Integer.parseInt(valeur(p, k).trim());
    }

    private static boolean booleen(Properties p, String k) throws IOException {
        String v = valeur(p, k).trim();
        if (!v.equals("true") && !v.equals("false")) throw new IOException("booleen invalide pour '" + k + "'");
        return Boolean.parseBoolean(v);
    }

    /** Verifie que la partie lue est une partie reellement possible, et recalcule l'etat. */
    private void verifierCoherence() throws IOException {
        if (mode != DEUX_JOUEURS && mode != CONTRE_MACHINE) throw new IOException("mode inconnu");
        if (profondeur < 1 || profondeur > 10) throw new IOException("complexite hors limites");
        if (strategieMachine != GameSearch.MINIMAX && strategieMachine != GameSearch.ALPHA_BETA)
            throw new IOException("strategie inconnue");
        if (strategieAide != GameSearch.MINIMAX && strategieAide != GameSearch.ALPHA_BETA)
            throw new IOException("strategie d'aide inconnue");
        if (aidesMax < 0 || aides[0] < 0 || aides[1] < 0 || aides[0] > aidesMax || aides[1] > aidesMax)
            throw new IOException("nombre d'aides incoherent");
        if (mode == DEUX_JOUEURS && !joueur1Commence) throw new IOException("premier joueur incoherent");

        // gravite : pas de pion "flottant"
        for (int c = 0; c < Connect4Position.COLS; c++) {
            boolean videVu = false;
            for (int r = Connect4Position.ROWS - 1; r >= 0; r--) {
                if (position.get(r, c) == Connect4Position.BLANK) videVu = true;
                else if (videVu) throw new IOException("pion en l'air dans la colonne " + (c + 1));
            }
        }
        int c1 = position.count(Connect4Position.HUMAN);
        int c2 = position.count(Connect4Position.PROGRAM);
        if (c1 > Connect4Position.PIONS_PAR_JOUEUR || c2 > Connect4Position.PIONS_PAR_JOUEUR)
            throw new IOException("trop de pions");
        if (c1 + c2 != nbCoups) throw new IOException("nombre de coups incoherent");
        int premier = joueur1Commence ? c1 : c2;
        int second = joueur1Commence ? c2 : c1;
        if (premier - second != 0 && premier - second != 1) throw new IOException("alternance des coups impossible");

        boolean g1 = jeu.wonPosition(position, GameSearch.HUMAN);
        boolean g2 = jeu.wonPosition(position, GameSearch.PROGRAM);
        if (g1 && g2) throw new IOException("deux gagnants");
        if (g1) etat = VICTOIRE_J1;
        else if (g2) etat = VICTOIRE_J2;
        else if (jeu.drawnPosition(position)) etat = NUL;
        else etat = EN_COURS;

        if (etat == EN_COURS) {
            boolean attendu = (premier == second) ? joueur1Commence : !joueur1Commence;
            if (joueurCourant != attendu) throw new IOException("joueur courant incoherent");
        } else if (g1) joueurCourant = GameSearch.HUMAN;
        else if (g2) joueurCourant = GameSearch.PROGRAM;
    }
}
