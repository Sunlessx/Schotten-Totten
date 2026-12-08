package package_plateau;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import package_carte.Carte;
import package_carte.TroupeElite;
import package_carte.TypeTroupeElite;
import package_joueur.Joueur;

/**
 * Plateau de jeu : la frontière composée de neuf bornes numérotées de 1 à 9.
 */
public class Plateau implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int NB_BORNES = 9;
    private final List<Borne> bornes;

    /**
     * Crée un plateau de neuf bornes vides.
     */
    public Plateau() {
        bornes = new ArrayList<Borne>();

        for (int i = 1; i <= NB_BORNES; i++) {
            bornes.add(new Borne(i));
        }
    }

    /**
     * Retourne la borne portant le numéro donné.
     *
     * @param numero numéro de la borne, entre 1 et 9
     * @return la borne correspondante
     * @throws IllegalArgumentException si le numéro est invalide
     */
    public Borne getBorne(int numero) {
        if (numero < 1 || numero > NB_BORNES) {
            throw new IllegalArgumentException("Numéro de borne invalide");
        }
        return bornes.get(numero - 1);
    }

    /**
     * Retourne toutes les bornes, de la première à la neuvième.
     *
     * @return une vue non modifiable des bornes
     */
    public List<Borne> getBornes() {
        return Collections.unmodifiableList(bornes);
    }

    /**
     * Associe les deux joueurs à chacune des bornes.
     *
     * @param j1 le premier joueur
     * @param j2 le second joueur
     */
    public void initialiserJoueurs(Joueur j1, Joueur j2) {
        for (Borne b : bornes) {
            b.initialiserJoueurs(j1, j2);
        }
    }

    /**
     * Compte les bornes revendiquées par un joueur.
     *
     * @param j le joueur
     * @return le nombre de bornes qu'il contrôle
     */
    public int compterBornes(Joueur j) {
        int total = 0;
        for (Borne b : bornes) {
            if (b.getProprietaire() == j) {
                total++;
            }
        }
        return total;
    }

    /**
     * Indique si un joueur contrôle un nombre donné de bornes adjacentes.
     *
     * @param j le joueur
     * @param nombre le nombre de bornes consécutives recherché
     * @return {@code true} si le joueur contrôle {@code nombre} bornes
     *         consécutives
     */
    public boolean aBornesAdjacentes(Joueur j, int nombre) {
        int serie = 0;
        for (Borne b : bornes) {
            if (b.getProprietaire() == j) {
                serie++;
                if (serie >= nombre) {
                    return true;
                }
            } else {
                serie = 0;
            }
        }
        return false;
    }

    /**
     * Compte les troupes d'élite d'un type donné posées du côté d'un joueur,
     * sur toutes les bornes (revendiquées ou non).
     *
     * @param j le joueur
     * @param type le type de troupe recherché
     * @return le nombre de troupes de ce type
     */
    public int compterTroupes(Joueur j, TypeTroupeElite type) {
        int total = 0;
        for (Borne b : bornes) {
            for (Carte c : b.getCartes(j)) {
                if (c instanceof TroupeElite && ((TroupeElite) c).getType() == type) {
                    total++;
                }
            }
        }
        return total;
    }
}
