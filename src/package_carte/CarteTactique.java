package package_carte;

import java.util.List;

import package_jeu.CoupInvalideException;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;

/**
 * Carte Tactique de la variante tactique.
 *
 * <p>Chaque sous-classe décrit où elle peut être jouée
 * ({@link #getBornesCibles(Partie, Joueur)}) et ce qu'elle produit
 * ({@link #appliquerEffet(Partie, Joueur, ActionJeu)}). Ajouter une nouvelle
 * carte au jeu revient donc à créer une sous-classe, sans modifier le
 * moteur.</p>
 */
public abstract class CarteTactique extends Carte {

    private static final long serialVersionUID = 1L;
    private final String nom;

    /**
     * Crée une carte Tactique.
     *
     * @param id identifiant unique de la carte
     * @param nom nom affiché de la carte
     * @throws IllegalArgumentException si le nom est vide
     */
    public CarteTactique(int id, String nom) {
        super(id);

        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Nom invalide");
        }

        this.nom = nom;
    }

    /**
     * Retourne le nom de la carte.
     *
     * @return le nom de la carte
     */
    public String getNom() {
        return nom;
    }

    /**
     * Retourne une courte description de l'effet de la carte.
     *
     * @return la description de l'effet
     */
    public abstract String getDescription();

    /**
     * Retourne les bornes sur lesquelles la carte peut être jouée par le
     * joueur donné. La liste est vide si la carte ne se joue pas sur une
     * borne (par exemple le Chasseur de tête) ou si aucune borne ne convient.
     *
     * @param p la partie en cours
     * @param j le joueur qui veut jouer la carte
     * @return les bornes cibles possibles
     */
    public abstract List<Borne> getBornesCibles(Partie p, Joueur j);

    /**
     * Indique si la carte peut être jouée dans l'état actuel de la partie
     * (indépendamment de la limite de cartes Tactique, vérifiée par la
     * partie).
     *
     * @param p la partie en cours
     * @param j le joueur qui veut jouer la carte
     * @return {@code true} si la carte peut être jouée
     */
    public boolean peutEtreJouee(Partie p, Joueur j) {
        return !getBornesCibles(p, j).isEmpty();
    }

    /**
     * Applique l'effet de la carte. La carte n'est retirée de la main du
     * joueur que par la partie, une fois l'effet appliqué sans erreur.
     *
     * @param p la partie en cours
     * @param j le joueur qui joue la carte
     * @param action l'action contenant les choix du joueur (borne, cibles)
     * @throws CoupInvalideException si les choix du joueur sont invalides
     */
    public abstract void appliquerEffet(Partie p, Joueur j, ActionJeu action)
            throws CoupInvalideException;

    @Override
    public String toString() {
        return nom;
    }
}
