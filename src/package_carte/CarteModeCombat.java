package package_carte;

import java.util.ArrayList;
import java.util.List;

import package_jeu.CoupInvalideException;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;
import package_plateau.ModeCombat;

/**
 * Carte Tactique « mode de combat » (Colin-Maillard ou Combat de boue) qui
 * se joue sur une tuile Borne et modifie les règles de sa revendication.
 */
public class CarteModeCombat extends CarteTactique {

    private static final long serialVersionUID = 1L;
    private final ModeCombat type;

    /**
     * Crée une carte mode de combat.
     *
     * @param id identifiant unique de la carte
     * @param type mode de combat apporté par la carte
     */
    public CarteModeCombat(int id, ModeCombat type) {
        super(id, getNomType(type));
        this.type = type;
    }

    private static String getNomType(ModeCombat type) {
        if (type == null) {
            throw new IllegalArgumentException("Type invalide");
        }

        switch (type) {
            case COLIN_MAILLARD:
                return "Colin-Maillard";
            case COMBAT_DE_BOUE:
                return "Combat de boue";
            default:
                throw new IllegalArgumentException("Mode de combat invalide");
        }
    }

    /**
     * Retourne le mode de combat de la carte.
     *
     * @return le mode de combat
     */
    public ModeCombat getType() {
        return type;
    }

    @Override
    public String getDescription() {
        if (type == ModeCombat.COLIN_MAILLARD) {
            return "Sur la borne, seule la somme des cartes compte "
                    + "(pas de combinaison).";
        }
        return "Sur la borne, chaque côté doit poser quatre cartes.";
    }

    @Override
    public List<Borne> getBornesCibles(Partie p, Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        for (Borne b : p.getPlateau().getBornes()) {
            if (!b.estRevendiquee() && !b.possedeModeCombat(type)) {
                bornes.add(b);
            }
        }
        return bornes;
    }

    @Override
    public void appliquerEffet(Partie p, Joueur j, ActionJeu action)
            throws CoupInvalideException {
        Borne borne = action.getBorne();
        if (borne == null || !getBornesCibles(p, j).contains(borne)) {
            throw new CoupInvalideException(
                    "Ce mode de combat ne peut pas être posé sur cette borne.");
        }
        if (!borne.poserModeCombat(this)) {
            throw new CoupInvalideException("Pose du mode de combat impossible.");
        }
    }
}
