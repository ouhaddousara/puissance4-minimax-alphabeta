package adv;

/**
 * Levee quand un positionnement n'est pas autorise (colonne pleine,
 * colonne inexistante, partie terminee, plus d'aide, ...).
 */
public class CoupInterditException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public CoupInterditException(String message) {
        super(message);
    }
}
