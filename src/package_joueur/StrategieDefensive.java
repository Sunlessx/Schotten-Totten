package package_joueur;

import java.util.List;

import package_carte.Carte;
import package_carte.CarteClan;
import package_carte.CarteRuse;
import package_carte.TypePioche;
import package_carte.TypeRuse;
import package_jeu.Partie;
import package_plateau.Borne;

/**
 * Stratégie défensive : elle privilégie les bornes où l'adversaire a déjà
 * posé le plus de cartes pour l'empêcher de les compléter, utilise la
 * Banshee pour défausser la carte la plus forte de la borne la plus avancée
 * de l'adversaire, et pioche une carte Tactique tant qu'elle n'en a aucune
 * en main.
 */
public class StrategieDefensive extends StrategieBase {

    private static final long serialVersionUID = 1L;
    private static final int BONUS_PAR_CARTE_ADVERSE = 25;
    private static final int CARTES_ADVERSES_MIN_BANSHEE = 2;

    /**
     * Crée une stratégie défensive. Elle ne mémorise aucun état propre.
     */
    public StrategieDefensive() {
        super();
    }

    @Override
    protected int bonusBorne(Partie partie, Joueur joueur, Borne borne) {
        Joueur adversaire = partie.getAdversaire(joueur);
        return BONUS_PAR_CARTE_ADVERSE * borne.getCartes(adversaire).size();
    }

    @Override
    public ActionJeu choisirAction(Partie partie, Joueur joueur) {
        ActionJeu banshee = essayerBanshee(partie, joueur);
        if (banshee != null) {
            return banshee;
        }
        return super.choisirAction(partie, joueur);
    }

    @Override
    public TypePioche choisirPioche(Partie partie, Joueur joueur) {
        List<TypePioche> possibles = partie.getTypesPiochePossibles();
        if (possibles.contains(TypePioche.TACTIQUE) && !possedeCarteTactique(joueur)) {
            return TypePioche.TACTIQUE;
        }
        return super.choisirPioche(partie, joueur);
    }

    private boolean possedeCarteTactique(Joueur joueur) {
        for (Carte c : joueur.getMain()) {
            if (!(c instanceof CarteClan)) {
                return true;
            }
        }
        return false;
    }

    private ActionJeu essayerBanshee(Partie partie, Joueur joueur) {
        CarteRuse banshee = null;
        for (Carte c : joueur.getMain()) {
            if (c instanceof CarteRuse && ((CarteRuse) c).getType() == TypeRuse.BANSHEE) {
                banshee = (CarteRuse) c;
            }
        }
        if (banshee == null || !partie.peutJouer(joueur, banshee)) {
            return null;
        }

        Joueur adversaire = partie.getAdversaire(joueur);
        Borne cible = null;
        int maxCartes = CARTES_ADVERSES_MIN_BANSHEE - 1;
        for (Borne b : banshee.getBornesCibles(partie, joueur)) {
            int nbCartes = b.getCartes(adversaire).size();
            if (nbCartes > maxCartes) {
                maxCartes = nbCartes;
                cible = b;
            }
        }
        if (cible == null) {
            return null;
        }

        Carte plusForte = null;
        for (Carte c : cible.getCartes(adversaire)) {
            if (plusForte == null || valeurEstimee(c) > valeurEstimee(plusForte)) {
                plusForte = c;
            }
        }
        return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, banshee, cible)
                .avecCible(plusForte, null);
    }
}
