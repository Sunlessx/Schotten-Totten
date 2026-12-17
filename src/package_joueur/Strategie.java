package package_joueur;

import java.io.Serializable;
import java.util.List;

import package_carte.TypePioche;
import package_carte.Carte;
import package_jeu.Partie;
import package_plateau.Borne;

/**
 * Stratégie de jeu d'un joueur virtuel (patron de conception Stratégie).
 *
 * <p>La stratégie décide de tout ce qui n'est pas imposé par les règles :
 * quelle carte jouer, où piocher et quelles bornes revendiquer. Elle est
 * sérialisable car elle est sauvegardée avec la partie.</p>
 */
public interface Strategie extends Serializable {

    /**
     * Choisit l'action du joueur pour ce tour.
     *
     * @param partie la partie en cours
     * @param joueur le joueur qui doit jouer
     * @return l'action choisie (jamais {@code null})
     */
    ActionJeu choisirAction(Partie partie, Joueur joueur);

    /**
     * Choisit la pioche dans laquelle le joueur pioche en fin de tour.
     *
     * @param partie la partie en cours
     * @param joueur le joueur qui doit piocher
     * @return le type de pioche choisi, ou {@code null} s'il n'y a rien à piocher
     */
    TypePioche choisirPioche(Partie partie, Joueur joueur);

    /**
     * Choisit les bornes que le joueur revendique après avoir joué.
     *
     * @param partie la partie en cours
     * @param joueur le joueur qui revendique
     * @return les bornes à revendiquer (éventuellement aucune)
     */
    List<Borne> choisirRevendications(Partie partie, Joueur joueur);
    
    /**
     * Choisit la carte à remettre sous sa pioche après avoir joué
     * le Chasseur de tête, selon la stratégie utilisée.
     *
     * @param joueur le joueur virtuel concerné
     * @return la carte choisie, ou {@code null} si la main est vide
     */
    Carte choisirCarteARemettre(Joueur joueur);
}
