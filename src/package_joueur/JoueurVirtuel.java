package package_joueur;

import java.util.List;

import package_carte.TypePioche;
import package_carte.Carte;
import package_jeu.Partie;
import package_plateau.Borne;

/**
 * Joueur contrôlé par l'ordinateur. Toutes ses décisions sont déléguées à sa
 * {@link Strategie}, qui peut être changée à tout moment.
 */
public class JoueurVirtuel extends Joueur {

    private static final long serialVersionUID = 1L;
    private Strategie strategie;
    private final boolean adaptatif;

    /**
     * Crée un joueur virtuel qui s'adapte pas .
     *
     * @param nom le nom du joueur
     * @param strategie la stratégie de jeu du joueur
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public JoueurVirtuel(String nom, Strategie strategie) {
        this(nom, strategie, false);
    }
    
    /**
     * Crée un joueur virtuel qui s'adapte en fonction
     * du nombre de bornes revendiquées par l'adversaire.
     *
     * @param nom le nom du joueur
     * @param strategie la stratégie de jeu du joueur
     * @param adaptatif si le joueur est adaptatif ou pas
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public JoueurVirtuel(String nom, Strategie strategie, boolean adaptatif) {
        super(nom);
        setStrategie(strategie);
        this.adaptatif = adaptatif;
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
     * Adapte la stratégie du joueur en fonction
     * du nombre de bornes revendiquées par l'adversaire
     * 
     * @param partie
     */
    private void adapterStrategie(Partie partie) {
        Joueur adversaire = partie.getAdversaire(this);
        int nbBornes = partie.getPlateau().compterBornes(adversaire);

        if (nbBornes >= 3) {
            if (!(strategie instanceof StrategieDefensive)) {
                setStrategie(new StrategieDefensive());
            }
        } else {
            if (!(strategie instanceof StrategieSimple)) {
                setStrategie(new StrategieSimple());
            }
        }
    }

    /**
     * Choisit l'action de ce tour selon la stratégie.
     *
     * @param partie la partie en cours
     * @return l'action choisie
     */
    public ActionJeu choisirAction(Partie partie) {
    	if (adaptatif) {
            adapterStrategie(partie);
        }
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
    
    public Carte choisirCarteARemettre() {
        return strategie.choisirCarteARemettre(this);
    }
}
