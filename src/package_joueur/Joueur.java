package package_joueur;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import package_carte.Carte;

/**
 * Joueur de Schotten Totten : il possède un nom, une main de cartes et compte
 * les cartes Tactique qu'il a jouées.
 *
 * <p>Cette classe ne contient aucune entrée/sortie : les décisions d'un
 * joueur humain sont recueillies par la vue (console ou interface graphique),
 * celles d'un joueur virtuel par sa {@link Strategie}.</p>
 */
public abstract class Joueur implements Serializable {

    private static final long serialVersionUID = 1L;
    private final String nom;
    private final List<Carte> main;
    private int nbTactiquesJouees;
    private boolean jokerDejaJoue;

    /**
     * Crée un joueur avec une main vide.
     *
     * @param nom le nom du joueur
     * @throws IllegalArgumentException si le nom est vide
     */
    protected Joueur(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Nom de joueur invalide");
        }
        this.nom = nom.trim();
        this.main = new ArrayList<Carte>();
        this.nbTactiquesJouees = 0;
        this.jokerDejaJoue = false;
    }

    /**
     * Retourne le nom du joueur.
     *
     * @return le nom du joueur
     */
    public String getNom() {
        return nom;
    }

    /**
     * Retourne la main du joueur.
     *
     * @return une vue non modifiable des cartes en main
     */
    public List<Carte> getMain() {
        return Collections.unmodifiableList(main);
    }

    /**
     * Retourne le nombre de cartes Tactique jouées par le joueur.
     *
     * @return le nombre de cartes Tactique jouées
     */
    public int getNbTactiquesJouees() {
        return nbTactiquesJouees;
    }

    /**
     * Ajoute une carte à la main du joueur.
     *
     * @param carte la carte reçue
     * @throws IllegalArgumentException si la carte est nulle
     */
    public void recevoirCarte(Carte carte) {
        if (carte == null) {
            throw new IllegalArgumentException("Carte invalide");
        }
        main.add(carte);
    }

    /**
     * Retire une carte de la main du joueur.
     *
     * @param carte la carte à retirer
     * @return {@code true} si la carte était dans la main
     */
    public boolean retirerCarte(Carte carte) {
        return main.remove(carte);
    }

    /**
     * Comptabilise une carte Tactique de plus jouée par le joueur.
     */
    public void incrementerTactiquesJouees() {
        nbTactiquesJouees++;
    }

    /**
     * Vide la main et remet le compteur de cartes Tactique à zéro, pour
     * préparer une nouvelle manche.
     */
    public void reinitialiser() {
        main.clear();
        nbTactiquesJouees = 0;
        jokerDejaJoue = false;
    }

    @Override
    public String toString() {
        return nom;
    }
    
    /**
     * Indique si le joueur a déjà joué un Joker durant la manche.
     *
     * @return true si un Joker a déjà été joué
     */
    public boolean aDejaJoueJoker() {
        return jokerDejaJoue;
    }
    
    /**
     * Mémorise que le joueur a joué un Joker.
     */
    public void enregistrerJokerJoue() {
        jokerDejaJoue = true;
    }
}
