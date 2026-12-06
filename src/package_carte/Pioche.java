package package_carte;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pile de cartes face cachée. Les cartes sont tirées par le dessus (début de
 * la liste) et les cartes remises « sous la pioche » sont ajoutées à la fin.
 */
public class Pioche implements Serializable {

    private static final long serialVersionUID = 1L;
    private final List<Carte> cartes;

    /**
     * Crée une pioche vide.
     */
    public Pioche() {
        cartes = new ArrayList<>();
    }

    /**
     * Ajoute une carte sous la pioche.
     *
     * @param c la carte à ajouter
     * @throws IllegalArgumentException si la carte est nulle ou déjà présente
     */
    public void ajouterCarte(Carte c) {
        if (c == null || cartes.contains(c)) {
            throw new IllegalArgumentException("Carte invalide ou déjà présente");
        }
        cartes.add(c);
    }

    /**
     * Mélange la pioche.
     */
    public void melanger() {
        Collections.shuffle(cartes);
    }

    /**
     * Retire et retourne la carte du dessus de la pioche.
     *
     * @return la carte tirée, ou {@code null} si la pioche est vide
     */
    public Carte tirer() {
        if (estVide()) {
            return null;
        }
        return cartes.remove(0);
    }

    /**
     * Indique si la pioche est vide.
     *
     * @return {@code true} si la pioche ne contient plus de carte
     */
    public boolean estVide() {
        return cartes.isEmpty();
    }

    /**
     * Retourne le nombre de cartes restantes.
     *
     * @return le nombre de cartes de la pioche
     */
    public int getNombreCartes() {
        return cartes.size();
    }

    /**
     * Retourne les cartes de la pioche, sans possibilité de les modifier.
     * Cette liste sert uniquement à calculer les cartes encore inconnues d'un
     * joueur (revendication anticipée).
     *
     * @return une vue non modifiable des cartes de la pioche
     */
    public List<Carte> getCartes() {
        return Collections.unmodifiableList(cartes);
    }
}
