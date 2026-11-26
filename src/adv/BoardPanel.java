package adv;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import javax.swing.*;

/**
 * Dessin de la grille : plateau bleu perce de trous, pions rouges / jaunes,
 * animation de chute, survol de colonne, mise en evidence de l'aide et de
 * l'alignement gagnant.
 */
public class BoardPanel extends JPanel {

    public interface Listener {
        void colonneCliquee(int col);
    }

    // ---- palette
    static final Color BG_TOP = new Color(0x0B1020);
    static final Color BG_BOTTOM = new Color(0x1B2440);
    static final Color BOARD_LIGHT = new Color(0x3B82F6);
    static final Color BOARD_DARK = new Color(0x1D4ED8);
    static final Color HOLE = new Color(0x0A0F1F);
    static final Color RED = new Color(0xEF4444);
    static final Color RED_DARK = new Color(0x991B1B);
    static final Color YELLOW = new Color(0xFACC15);
    static final Color YELLOW_DARK = new Color(0xA16207);
    static final Color HINT = new Color(0x34D399);

    static final int CELL = 82;
    static final int PAD = 22;
    static final int TOP = 66;
    static final int LABELS = 30;

    private Connect4Position position = new Connect4Position();
    private Listener listener;

    private int hoverCol = -1;
    private boolean hoverActif = false;
    private Color hoverCouleur = RED;

    private int hintCol = -1;
    private int[] gagnant = null;
    private float phase = 0f;

    // animation de chute
    private int animRow = -1, animCol = -1, animBounces = 0;
    private double animY, animVY, animTarget;
    private Color animCouleur;
    private Runnable animFin;
    private Timer animTimer;
    private final Timer pulse;

    private Area plateau;

    public BoardPanel() {
        setOpaque(true);
        setPreferredSize(new Dimension(2 * PAD + Connect4Position.COLS * CELL,
                TOP + Connect4Position.ROWS * CELL + LABELS + PAD / 2));
        MouseAdapter ma = new MouseAdapter() {
            public void mouseMoved(MouseEvent e) {
                int c = colonneAt(e.getX());
                if (c != hoverCol) { hoverCol = c; repaint(); }
                setCursor(c >= 0 && hoverActif ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
            public void mouseExited(MouseEvent e) { hoverCol = -1; repaint(); }
            public void mouseClicked(MouseEvent e) {
                int c = colonneAt(e.getX());
                if (c >= 0 && listener != null) listener.colonneCliquee(c);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        pulse = new Timer(40, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (hintCol >= 0 || gagnant != null) {
                    phase += 0.18f;
                    repaint();
                }
            }
        });
        pulse.start();
    }

    // ------------------------------------------------------------ API

    public void setListener(Listener l) { listener = l; }

    public void setPosition(Connect4Position p) { position = p; repaint(); }

    public void setHoverActif(boolean actif, Color couleur) {
        hoverActif = actif;
        if (couleur != null) hoverCouleur = couleur;
        repaint();
    }

    public void setHint(int col) { hintCol = col; repaint(); }

    public void setGagnant(int[] cells) { gagnant = cells; repaint(); }

    public boolean isAnimating() { return animRow >= 0; }

    public static Color couleur(boolean rouge) { return rouge ? RED : YELLOW; }

    /** Fait tomber un pion dans (row, col) puis appelle 'fin'. */
    public void animateDrop(int row, int col, Color couleur, Runnable fin) {
        animRow = row; animCol = col; animCouleur = couleur; animFin = fin;
        animY = TOP - CELL * 0.6;
        animTarget = cy(row);
        animVY = 2; animBounces = 0;
        if (animTimer != null) animTimer.stop();
        animTimer = new Timer(14, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                animVY += 1.7;
                animY += animVY;
                if (animY >= animTarget) {
                    animY = animTarget;
                    if (animBounces < 1 && animVY > 7) {
                        animVY = -animVY * 0.25;
                        animBounces++;
                    } else {
                        animTimer.stop();
                        animRow = -1;
                        Runnable r = animFin;
                        animFin = null;
                        repaint();
                        if (r != null) r.run();
                        return;
                    }
                }
                repaint();
            }
        });
        animTimer.start();
    }

    // ------------------------------------------------------------ geometrie

    private int colonneAt(int x) {
        int c = (x - PAD) / CELL;
        if (x < PAD || c < 0 || c >= Connect4Position.COLS) return -1;
        return c;
    }

    private static int cx(int c) { return PAD + c * CELL + CELL / 2; }
    private static int cy(int r) { return TOP + r * CELL + CELL / 2; }

    private Area buildPlateau() {
        int w = Connect4Position.COLS * CELL, h = Connect4Position.ROWS * CELL;
        Area a = new Area(new RoundRectangle2D.Double(PAD, TOP, w, h, 34, 34));
        double r = CELL * 0.40;
        for (int row = 0; row < Connect4Position.ROWS; row++)
            for (int col = 0; col < Connect4Position.COLS; col++)
                a.subtract(new Area(new Ellipse2D.Double(cx(col) - r, cy(row) - r, 2 * r, 2 * r)));
        return a;
    }

    // ------------------------------------------------------------ dessin

    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, BG_TOP, 0, getHeight(), BG_BOTTOM));
        g.fillRect(0, 0, getWidth(), getHeight());

        if (plateau == null) plateau = buildPlateau();
        double hr = CELL * 0.40;

        // fond des trous
        g.setColor(HOLE);
        for (int r = 0; r < Connect4Position.ROWS; r++)
            for (int c = 0; c < Connect4Position.COLS; c++)
                g.fill(new Ellipse2D.Double(cx(c) - hr, cy(r) - hr, 2 * hr, 2 * hr));

        // colonne survolee
        if (hoverActif && hoverCol >= 0 && !isAnimating()) {
            g.setColor(new Color(255, 255, 255, 18));
            g.fill(new RoundRectangle2D.Double(PAD + hoverCol * CELL + 4, TOP - 8, CELL - 8,
                    Connect4Position.ROWS * CELL + 12, 22, 22));
        }

        // pions poses
        for (int r = 0; r < Connect4Position.ROWS; r++) {
            for (int c = 0; c < Connect4Position.COLS; c++) {
                int v = position.get(r, c);
                if (v == Connect4Position.BLANK) continue;
                if (isAnimating() && r == animRow && c == animCol) continue;
                dessinerPion(g, cx(c), cy(r), v == adv_rougeValeur() ? RED : YELLOW, 1f);
            }
        }
        // pion en chute
        if (isAnimating()) dessinerPion(g, cx(animCol), (int) animY, animCouleur, 1f);

        // pion fantome au-dessus de la colonne survolee
        if (hoverActif && hoverCol >= 0 && !isAnimating()
                && position.nextFreeRow(hoverCol) >= 0) {
            dessinerPion(g, cx(hoverCol), TOP - CELL / 2 + 8, hoverCouleur, 0.85f);
        }

        // plateau
        g.setPaint(new LinearGradientPaint(0, TOP, 0, TOP + Connect4Position.ROWS * CELL,
                new float[]{0f, 1f}, new Color[]{BOARD_LIGHT, BOARD_DARK}));
        g.fill(plateau);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(PAD + 1, TOP + 1, Connect4Position.COLS * CELL - 2,
                Connect4Position.ROWS * CELL - 2, 34, 34));
        // liserés des trous
        g.setStroke(new BasicStroke(2.5f));
        for (int r = 0; r < Connect4Position.ROWS; r++) {
            for (int c = 0; c < Connect4Position.COLS; c++) {
                g.setColor(new Color(0, 0, 40, 90));
                g.draw(new Ellipse2D.Double(cx(c) - hr, cy(r) - hr, 2 * hr, 2 * hr));
            }
        }

        // alignement gagnant
        if (gagnant != null) {
            float a = 0.55f + 0.45f * (float) Math.sin(phase);
            g.setStroke(new BasicStroke(5f));
            for (int i = 0; i < gagnant.length; i++) {
                int r = gagnant[i] / Connect4Position.COLS, c = gagnant[i] % Connect4Position.COLS;
                g.setColor(new Color(1f, 1f, 1f, a));
                g.draw(new Ellipse2D.Double(cx(c) - hr - 4, cy(r) - hr - 4, 2 * hr + 8, 2 * hr + 8));
            }
        }

        // aide
        if (hintCol >= 0) {
            float a = 0.5f + 0.5f * (float) Math.sin(phase);
            int r = position.nextFreeRow(hintCol);
            g.setStroke(new BasicStroke(4f));
            if (r >= 0) {
                g.setColor(new Color(HINT.getRed(), HINT.getGreen(), HINT.getBlue(), (int) (120 + 135 * a)));
                g.draw(new Ellipse2D.Double(cx(hintCol) - hr - 3, cy(r) - hr - 3, 2 * hr + 6, 2 * hr + 6));
            }
            int ax = cx(hintCol), ay = TOP - 20 - (int) (6 * a);
            g.setColor(new Color(HINT.getRed(), HINT.getGreen(), HINT.getBlue(), 230));
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(ax - 14, ay - 12);
            arrow.lineTo(ax + 14, ay - 12);
            arrow.lineTo(ax, ay + 8);
            arrow.closePath();
            g.fill(arrow);
        }

        // numeros de colonnes
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        for (int c = 0; c < Connect4Position.COLS; c++) {
            boolean h = c == hoverCol && hoverActif;
            g.setColor(h ? Color.WHITE : new Color(0x94A3B8));
            String s = String.valueOf(c + 1);
            g.drawString(s, cx(c) - fm.stringWidth(s) / 2, TOP + Connect4Position.ROWS * CELL + 22);
        }
        g.dispose();
    }

    /** Un pion de valeur HUMAN prend la couleur fixee par le plus recent appel a setCouleursJoueur1. */
    private boolean joueur1Rouge = true;
    public void setJoueur1Rouge(boolean b) { joueur1Rouge = b; repaint(); }
    private int adv_rougeValeur() {
        return joueur1Rouge ? Connect4Position.HUMAN : Connect4Position.PROGRAM;
    }

    private void dessinerPion(Graphics2D g, int x, int y, Color base, float alpha) {
        double r = CELL * 0.42;
        Color dark = base == RED ? RED_DARK : YELLOW_DARK;
        Composite old = g.getComposite();
        if (alpha < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x - r * 0.3, y - r * 0.35), (float) (r * 1.5),
                new float[]{0f, 0.55f, 1f},
                new Color[]{base.brighter(), base, dark}));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        // anneau interieur
        g.setColor(new Color(0, 0, 0, 45));
        g.setStroke(new BasicStroke(2f));
        double ir = r * 0.66;
        g.draw(new Ellipse2D.Double(x - ir, y - ir, 2 * ir, 2 * ir));
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new Ellipse2D.Double(x - r * 0.55, y - r * 0.72, r * 0.8, r * 0.38));
        g.setComposite(old);
    }
}
