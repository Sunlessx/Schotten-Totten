package package_joueur;

import java.util.List;

import package_carte.TypePioche;
import package_jeu.Partie;
import package_plateau.Borne;

/**
 * Joueur contrôlé par l'ordinateur. Toutes ses décisions sont déléguées à sa
 * {@link Strategie}, qui peut être changée à tout moment.
 */
public class JoueurVirtuel extends Joueur {

    private static final long serialVersionUID = 1L;
    private Strategie strategie;

    /**
     * Crée un joueur virtuel.
     *
     * @param nom le nom du joueur
     * @param strategie la stratégie de jeu du joueur
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public JoueurVirtuel(String nom, Strategie strategie) {
        super(nom);
        setStrategie(strategie);
    }

    /**
     * Retourne la stratégie du joueur.
     *
     * @return la stratégie actuelle
     */
    public Strategie getStrategie() {
        return strategie;
    }

    /**
     * Change la stratégie du joueur.
     *
     * @param strategie la nouvelle stratégie
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public final void setStrategie(Strategie strategie) {
        if (strategie == null) {
            throw new IllegalArgumentException("Stratégie invalide");
        }
        this.strategie = strategie;
    }

    /**
     * Choisit l'action de ce tour selon la stratégie.
     *
     * @param partie la partie en cours
     * @return l'action choisie
     */
    public ActionJeu choisirAction(Partie partie) {
        return strategie.choisirAction(partie, this);
    }

    /**
     * Choisit la pioche dans laquelle piocher selon la stratégie.
     *
     * @param partie la partie en cours
     * @return le type de pioche, ou {@code null} s'il n'y a rien à piocher
     */
    public TypePioche choisirPioche(Partie partie) {
        return strategie.choisirPioche(partie, this);
    }

    /**
     * Choisit les bornes à revendiquer selon la stratégie.
     *
     * @param partie la partie en cours
     * @return les bornes à revendiquer
     */
    public List<Borne> choisirRevendications(Partie partie) {
        return strategie.choisirRevendications(partie, this);
    }
}
