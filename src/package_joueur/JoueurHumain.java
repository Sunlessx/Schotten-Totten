package package_joueur;

/**
 * Joueur physique. Ses choix sont saisis par la vue (console ou interface
 * graphique) puis transmis à la partie sous forme d'{@link ActionJeu}.
 */
public class JoueurHumain extends Joueur {

    private static final long serialVersionUID = 1L;

    /**
     * Crée un joueur humain.
     *
     * @param nom le nom du joueur
     */
    public JoueurHumain(String nom) {
        super(nom);
    }
}
