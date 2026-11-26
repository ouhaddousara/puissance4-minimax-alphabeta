package adv;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.File;
import java.io.IOException;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Interface graphique du Puissance 4.
 * Tout le jeu passe par GameSession / Connect4 / GameSearch ; ici on ne fait
 * qu'afficher et relayer les actions du joueur.
 */
public class Connect4GUI extends JPanel implements BoardPanel.Listener {

    // ---- theme
    static final Color BG = new Color(0x0B1020);
    static final Color CARD = new Color(0x141B33);
    static final Color CARD_BORDER = new Color(0x26304F);
    static final Color TEXT = new Color(0xE5E9F5);
    static final Color MUTED = new Color(0x8F9BBF);
    static final Color ACCENT = new Color(0x3B82F6);
    static final Color OK = new Color(0x34D399);
    static final Color ERR = new Color(0xF87171);
    static final Font F_BASE = new Font("SansSerif", Font.PLAIN, 13);
    static final Font F_BOLD = new Font("SansSerif", Font.BOLD, 13);

    private static final int[] PROFONDEURS = {2, 4, 6, 8};
    private static final String[] NIVEAUX = {
            "Facile  (profondeur 2)", "Moyen  (profondeur 4)",
            "Difficile  (profondeur 6)", "Expert  (profondeur 8)"};
    private static final String[] STRATEGIES = {"Minimax", "Alpha-bêta (élagage)"};

    private GameSession session = new GameSession();
    private final BoardPanel board = new BoardPanel();
    private boolean occupe = false;
    private int generation = 0;

    // reglages
    private final JComboBox<String> cbMode = combo("Contre la machine", "Deux joueurs");
    private final JComboBox<String> cbPremier = combo("Je commence (rouge)", "La machine commence (rouge)");
    private final JComboBox<String> cbNiveau = combo(NIVEAUX);
    private final JComboBox<String> cbStratMachine = combo(STRATEGIES);
    private final JComboBox<String> cbStratAide = combo(STRATEGIES);
    private final JSpinner spAides = new JSpinner(new SpinnerNumberModel(3, 0, 10, 1));

    // etat
    private final PlayerRow rowJ1 = new PlayerRow();
    private final PlayerRow rowJ2 = new PlayerRow();
    private final JLabel lblRecherche = label(" ", MUTED, new Font("SansSerif", Font.PLAIN, 12));
    private final RoundButton btnAide = new RoundButton("Demander de l'aide", new Color(0x0F766E));
    private final JLabel banner = new JLabel("", SwingConstants.CENTER);
    private final JPanel bannerBox = new JPanel(new BorderLayout());

    public Connect4GUI() {
        super(new BorderLayout(16, 0));
        setBackground(BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        // ---- zone de jeu
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setOpaque(false);
        JLabel title = new JLabel("PUISSANCE 4");
        title.setFont(new Font("SansSerif", Font.BOLD, 26));
        title.setForeground(TEXT);
        left.add(title, BorderLayout.NORTH);
        left.add(board, BorderLayout.CENTER);

        bannerBox.setBackground(CARD);
        bannerBox.setBorder(new CompoundBorder(new RoundBorder(CARD_BORDER, 14), new EmptyBorder(10, 14, 10, 14)));
        banner.setFont(F_BOLD);
        banner.setForeground(TEXT);
        bannerBox.add(banner, BorderLayout.CENTER);
        left.add(bannerBox, BorderLayout.SOUTH);
        add(left, BorderLayout.CENTER);

        // ---- barre laterale
        add(construireSidebar(), BorderLayout.EAST);

        board.setListener(this);
        btnAide.addActionListener(e -> demanderAide());

        // touches 1 a 7
        for (int i = 1; i <= Connect4Position.COLS; i++) {
            final int col = i - 1;
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(String.valueOf(i)), "col" + i);
            getActionMap().put("col" + i, new AbstractAction() {
                public void actionPerformed(ActionEvent e) { colonneCliquee(col); }
            });
        }

        cbMode.addActionListener(e -> cbPremier.setEnabled(cbMode.getSelectedIndex() == 0));
        cbStratMachine.setSelectedIndex(1);
        cbStratAide.setSelectedIndex(1);
        cbNiveau.setSelectedIndex(1);
        nouvellePartie();
    }

    // ================================================================ construction

    private JPanel construireSidebar() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(318, 10));

        Card reglages = new Card("Réglages");
        reglages.add(champ("Mode de jeu", cbMode));
        reglages.add(champ("Premier joueur", cbPremier));
        reglages.add(champ("Complexité", cbNiveau));
        reglages.add(champ("Stratégie de la machine", cbStratMachine));
        reglages.add(champ("Stratégie de l'aide", cbStratAide));
        JPanel ligneAides = new JPanel(new BorderLayout(8, 0));
        ligneAides.setOpaque(false);
        ligneAides.add(label("Aides autorisées par joueur", MUTED, F_BASE), BorderLayout.CENTER);
        spAides.setPreferredSize(new Dimension(64, 26));
        ligneAides.add(spAides, BorderLayout.EAST);
        ligneAides.setAlignmentX(LEFT_ALIGNMENT);
        reglages.add(ligneAides);
        side.add(reglages);
        side.add(Box.createVerticalStrut(10));

        RoundButton nouvelle = new RoundButton("Nouvelle partie", ACCENT);
        nouvelle.addActionListener(e -> nouvellePartie());
        nouvelle.setAlignmentX(LEFT_ALIGNMENT);
        nouvelle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        side.add(nouvelle);
        side.add(Box.createVerticalStrut(10));

        Card etat = new Card("Partie en cours");
        rowJ1.setAlignmentX(LEFT_ALIGNMENT);
        rowJ2.setAlignmentX(LEFT_ALIGNMENT);
        etat.add(rowJ1);
        etat.add(Box.createVerticalStrut(6));
        etat.add(rowJ2);
        etat.add(Box.createVerticalStrut(8));
        lblRecherche.setAlignmentX(LEFT_ALIGNMENT);
        lblRecherche.setPreferredSize(new Dimension(250, 18));
        etat.add(lblRecherche);
        side.add(etat);
        side.add(Box.createVerticalStrut(10));

        btnAide.setAlignmentX(LEFT_ALIGNMENT);
        btnAide.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        side.add(btnAide);
        side.add(Box.createVerticalStrut(8));

        JPanel io = new JPanel(new GridLayout(1, 2, 8, 0));
        io.setOpaque(false);
        RoundButton sauver = new RoundButton("Sauvegarder", new Color(0x334155));
        RoundButton charger = new RoundButton("Charger", new Color(0x334155));
        sauver.addActionListener(e -> sauvegarder());
        charger.addActionListener(e -> charger());
        io.add(sauver);
        io.add(charger);
        io.setAlignmentX(LEFT_ALIGNMENT);
        io.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        side.add(io);
        side.add(Box.createVerticalGlue());
        return side;
    }

    private static JComboBox<String> combo(String... items) {
        JComboBox<String> c = new JComboBox<String>(items);
        c.setFont(F_BASE);
        c.setBackground(new Color(0x1E2747));
        c.setForeground(TEXT);
        c.setFocusable(false);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    private static JLabel label(String t, Color c, Font f) {
        JLabel l = new JLabel(t);
        l.setForeground(c);
        l.setFont(f);
        return l;
    }

    private static JPanel champ(String titre, JComponent comp) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = label(titre, MUTED, new Font("SansSerif", Font.PLAIN, 12));
        l.setAlignmentX(LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(3));
        comp.setAlignmentX(LEFT_ALIGNMENT);
        p.add(comp);
        p.add(Box.createVerticalStrut(8));
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    // ================================================================ logique d'interface

    private void nouvellePartie() {
        generation++;
        occupe = false;
        board.setHint(-1);
        session.nouvellePartie(
                cbMode.getSelectedIndex() == 0 ? GameSession.CONTRE_MACHINE : GameSession.DEUX_JOUEURS,
                cbPremier.getSelectedIndex() == 0,
                PROFONDEURS[cbNiveau.getSelectedIndex()],
                cbStratMachine.getSelectedIndex(),
                cbStratAide.getSelectedIndex(),
                ((Integer) spAides.getValue()).intValue());
        rafraichir();
        messageTour();
        if (session.tourMachine()) lancerMachine();
    }

    public void colonneCliquee(int col) {
        if (occupe || board.isAnimating()) return;
        try {
            if (session.tourMachine()) throw new CoupInterditException("C'est à la machine de jouer.");
            appliquerCoup(col);
        } catch (CoupInterditException e) {
            erreur(e.getMessage());
        }
    }

    private void appliquerCoup(int col) {
        final int gen = generation;
        boolean joueur = session.getJoueurCourant();
        int ligne = session.jouer(col);
        occupe = true;
        board.setHint(-1);
        board.setJoueur1Rouge(session.estRouge(true));
        board.setHoverActif(false, null);
        board.setPosition(session.getPosition());
        board.animateDrop(ligne, col, BoardPanel.couleur(session.estRouge(joueur)), () -> {
            if (gen != generation) return;
            apresCoup();
        });
    }

    private void apresCoup() {
        occupe = false;
        rafraichir();
        if (session.getEtat() != GameSession.EN_COURS) {
            finDePartie();
            return;
        }
        messageTour();
        if (session.tourMachine()) lancerMachine();
    }

    private void lancerMachine() {
        occupe = true;
        final int gen = generation;
        rafraichir();
        info("La machine réfléchit…");
        new SwingWorker<Integer, Void>() {
            protected Integer doInBackground() {
                return Integer.valueOf(session.calculerCoupMachine());
            }
            protected void done() {
                if (gen != generation) return;
                try {
                    int col = get().intValue();
                    lblRecherche.setText(texteRecherche());
                    appliquerCoup(col);
                } catch (Exception e) {
                    occupe = false;
                    rafraichir();
                    erreur("Erreur de la machine : " + e.getMessage());
                }
            }
        }.execute();
    }

    private void demanderAide() {
        if (occupe || board.isAnimating()) return;
        try {
            session.verifierAide();
        } catch (CoupInterditException e) {
            erreur(e.getMessage());
            return;
        }
        occupe = true;
        final int gen = generation;
        rafraichir();
        info("Calcul du meilleur coup…");
        new SwingWorker<Integer, Void>() {
            protected Integer doInBackground() {
                return Integer.valueOf(session.calculerAide());
            }
            protected void done() {
                if (gen != generation) return;
                occupe = false;
                try {
                    int col = get().intValue();
                    session.consommerAide();
                    board.setHint(col);
                    lblRecherche.setText(texteRecherche());
                    rafraichir();
                    succes("Conseil : jouez dans la colonne " + (col + 1) + ".");
                } catch (Exception e) {
                    rafraichir();
                    Throwable c = e.getCause() != null ? e.getCause() : e;
                    erreur(c.getMessage());
                }
            }
        }.execute();
    }

    private void sauvegarder() {
        if (occupe) { erreur("Patientez : un calcul est en cours."); return; }
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Partie Puissance 4 (*.p4)", "p4"));
        fc.setSelectedFile(new File("partie.p4"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".p4")) f = new File(f.getPath() + ".p4");
        try {
            session.sauvegarder(f);
            succes("Partie sauvegardée : " + f.getName());
        } catch (IOException e) {
            erreur("Sauvegarde impossible : " + e.getMessage());
        }
    }

    private void charger() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Partie Puissance 4 (*.p4)", "p4"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            GameSession s = GameSession.charger(fc.getSelectedFile());
            generation++;
            occupe = false;
            session = s;
            board.setHint(-1);
            synchroniserReglages();
            rafraichir();
            if (session.getEtat() != GameSession.EN_COURS) finDePartie();
            else {
                succes("Partie restituée (" + session.getNbCoups() + " coups joués).");
                if (session.tourMachine()) lancerMachine();
            }
        } catch (IOException e) {
            erreur(e.getMessage());
            JOptionPane.showMessageDialog(this, e.getMessage(), "Chargement impossible",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void synchroniserReglages() {
        cbMode.setSelectedIndex(session.getMode() == GameSession.CONTRE_MACHINE ? 0 : 1);
        cbPremier.setSelectedIndex(session.isJoueur1Commence() ? 0 : 1);
        int best = 0;
        for (int i = 0; i < PROFONDEURS.length; i++) {
            if (Math.abs(PROFONDEURS[i] - session.getProfondeur())
                    < Math.abs(PROFONDEURS[best] - session.getProfondeur())) best = i;
        }
        cbNiveau.setSelectedIndex(best);
        cbStratMachine.setSelectedIndex(session.getStrategieMachine());
        cbStratAide.setSelectedIndex(session.getStrategieAide());
        spAides.setValue(Integer.valueOf(session.getAidesMax()));
    }

    private void finDePartie() {
        String msg;
        int e = session.getEtat();
        boolean vsMachine = session.getMode() == GameSession.CONTRE_MACHINE;
        if (e == GameSession.NUL) {
            msg = "Match nul : la grille est pleine.";
            info(msg);
        } else {
            boolean j1 = e == GameSession.VICTOIRE_J1;
            if (vsMachine) msg = j1 ? "Bravo, vous avez gagné !" : "La machine a gagné.";
            else msg = session.nomJoueur(j1) + " gagne la partie !";
            succes(msg);
        }
        rafraichir();
        JOptionPane.showMessageDialog(this, msg, "Fin de la partie", JOptionPane.INFORMATION_MESSAGE);
    }

    private void messageTour() {
        if (session.getEtat() != GameSession.EN_COURS) return;
        boolean j = session.getJoueurCourant();
        if (session.getMode() == GameSession.CONTRE_MACHINE && j == GameSearch.HUMAN)
            info("À vous de jouer : cliquez sur une colonne (ou touches 1 à 7).");
        else if (session.getMode() == GameSession.DEUX_JOUEURS)
            info(session.nomJoueur(j) + " : choisissez une colonne.");
    }

    private String texteRecherche() {
        return String.format("Dernière recherche : %,d nœuds", session.getNoeudsDerniereRecherche());
    }

    private void rafraichir() {
        board.setJoueur1Rouge(session.estRouge(true));
        board.setPosition(session.getPosition());
        board.setGagnant(session.ligneGagnante());
        boolean enCours = session.getEtat() == GameSession.EN_COURS;
        boolean jc = session.getJoueurCourant();
        board.setHoverActif(enCours && !occupe && !session.tourMachine(),
                BoardPanel.couleur(session.estRouge(jc)));

        rowJ1.maj(session, true, enCours && jc);
        rowJ2.maj(session, false, enCours && !jc);

        int restantes = enCours ? session.getAidesRestantes(jc) : 0;
        btnAide.setText("Demander de l'aide  (" + restantes + " restante" + (restantes > 1 ? "s" : "") + ")");
        btnAide.setEnabled(enCours && !occupe && !session.tourMachine() && restantes > 0);
        if (session.getNoeudsDerniereRecherche() == 0) lblRecherche.setText(" ");
    }

    // ---- bandeau de messages
    private void info(String s) { banner.setForeground(TEXT); banner.setText(s); }
    private void succes(String s) { banner.setForeground(OK); banner.setText(s); }
    private void erreur(String s) {
        banner.setForeground(ERR);
        banner.setText(s);
        try { Toolkit.getDefaultToolkit().beep(); } catch (Throwable t) { /* ignore */ }
    }

    // ================================================================ composants

    /** Carte arrondie avec un titre. */
    static class Card extends JPanel {
        Card(String titre) {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(14, 16, 8, 16));
            JLabel t = label(titre.toUpperCase(), MUTED, new Font("SansSerif", Font.BOLD, 11));
            t.setAlignmentX(LEFT_ALIGNMENT);
            add(t);
            add(Box.createVerticalStrut(10));
            setAlignmentX(LEFT_ALIGNMENT);
        }
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(CARD);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g.setColor(CARD_BORDER);
            g.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Ligne "pastille + nom + pions + aides" pour un joueur. */
    static class PlayerRow extends JPanel {
        private final JLabel nom = label(" ", TEXT, F_BOLD);
        private final JLabel info = label(" ", MUTED, new Font("SansSerif", Font.PLAIN, 12));
        private Color pastille = BoardPanel.RED;
        private boolean actif = false;

        PlayerRow() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(7, 38, 7, 8));
            nom.setAlignmentX(LEFT_ALIGNMENT);
            info.setAlignmentX(LEFT_ALIGNMENT);
            add(nom);
            add(info);
        }
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        void maj(GameSession s, boolean joueur, boolean actif) {
            this.actif = actif;
            this.pastille = BoardPanel.couleur(s.estRouge(joueur));
            nom.setText(s.nomJoueur(joueur) + (actif ? "   ◄ à jouer" : ""));
            info.setText(s.pionsRestants(joueur) + " pions restants  ·  " + s.getAidesRestantes(joueur) + " aide(s)");
            repaint();
        }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (actif) {
                g.setColor(new Color(255, 255, 255, 18));
                g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                g.setColor(new Color(pastille.getRed(), pastille.getGreen(), pastille.getBlue(), 160));
                g.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
            }
            int d = 20, y = (getHeight() - d) / 2;
            g.setPaint(new RadialGradientPaint(new Point2D.Double(14, y + 6), 20,
                    new float[]{0f, 1f}, new Color[]{pastille.brighter(), pastille.darker()}));
            g.fill(new Ellipse2D.Double(9, y, d, d));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Bordure arrondie. */
    static class RoundBorder extends AbstractBorder {
        private final Color c;
        private final int r;
        RoundBorder(Color c, int r) { this.c = c; this.r = r; }
        public void paintBorder(Component comp, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c);
            g.draw(new RoundRectangle2D.Double(x, y, w - 1, h - 1, r, r));
            g.dispose();
        }
        public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
    }

    /** Bouton plat arrondi. */
    static class RoundButton extends JButton {
        private final Color base;
        RoundButton(String t, Color base) {
            super(t);
            this.base = base;
            setFont(F_BOLD);
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 14, 10, 14));
        }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = !isEnabled() ? new Color(0x2A3350)
                    : getModel().isPressed() ? base.darker()
                    : getModel().isRollover() ? base.brighter() : base;
            g.setColor(c);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
            g.dispose();
            if (!isEnabled()) setForeground(new Color(0x6B7699)); else setForeground(Color.WHITE);
            super.paintComponent(g0);
        }
    }

    // ================================================================ main

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                JFrame f = new JFrame("Puissance 4  -  Recherche adversiale");
                f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                f.setContentPane(new Connect4GUI());
                f.pack();
                f.setLocationRelativeTo(null);
                f.setResizable(false);
                f.setVisible(true);
            }
        });
    }
}
