package package_carte;

import java.util.ArrayList;
import java.util.List;

import package_jeu.CoupInvalideException;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;

/**
 * Extension : carte Tactique « Rempart ».
 *
 * <p>Elle se joue sur une borne non revendiquée et protège les cartes du
 * joueur qui la pose sur cette borne : elles ne peuvent plus être ciblées par
 * une Banshee ni par un Traître adverse. La carte part ensuite dans la
 * défausse, la protection reste.</p>
 */
public class CarteRempart extends CarteTactique {

    private static final long serialVersionUID = 1L;

    /**
     * Crée une carte Rempart.
     *
     * @param id identifiant unique de la carte
     */
    public CarteRempart(int id) {
        super(id, "Rempart");
    }

    @Override
    public String getDescription() {
        return "Protège vos cartes sur la borne choisie contre la Banshee "
                + "et le Traître adverses.";
    }

    @Override
    public List<Borne> getBornesCibles(Partie p, Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        for (Borne b : p.getPlateau().getBornes()) {
            if (!b.estRevendiquee() && !b.estProtegee(j)) {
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
                    "Le Rempart ne peut pas être posé sur cette borne.");
        }
        borne.proteger(j);
        p.defausser(this);
    }
}
