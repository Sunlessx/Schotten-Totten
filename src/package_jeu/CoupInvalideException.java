package package_jeu;

/**
 * Exception levée lorsqu'un joueur tente une action interdite par les règles
 * (carte absente de la main, borne complète, pioche vide, ...).
 *
 * <p>Son message explique la raison du refus et peut être affiché tel quel à
 * l'utilisateur ; la partie n'est pas modifiée quand elle est levée.</p>
 */
public class CoupInvalideException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Crée une exception avec un message explicatif.
     *
     * @param message la raison pour laquelle le coup est invalide
     */
    public CoupInvalideException(String message) {
        super(message);
    }
}
