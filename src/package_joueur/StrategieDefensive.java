package package_joueur;

import java.util.List;
import java.util.Set;

import package_carte.CarteModeCombat;
import package_carte.CarteRempart;
import package_combinaison.Combinaison;
import package_combinaison.EvaluateurCombinaison;
import package_plateau.ModeCombat;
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
        ActionJeu tactique = essayerAutresTactiques(partie, joueur);
        if (tactique != null) {
            return tactique;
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
    
    @Override
    protected boolean estCarteSupportee(Carte carte) {
        return true;
    }
    
    private ActionJeu essayerTraitre(Partie partie,
            Joueur joueur, CarteRuse ruse) {
        Joueur adversaire = partie.getAdversaire(joueur);
        ActionJeu meilleure = null;
        int meilleurScore = Integer.MIN_VALUE;
        for (Borne source : ruse.getBornesCibles(partie, joueur)) {
            for (Carte cible : source.getCartes(adversaire)) {
                if (!(cible instanceof CarteClan)) {
                    continue;
                }
                for (Borne destination : partie.getBornesAccessibles(joueur)) {
                    int score = evaluerPose(partie, joueur, cible, destination)
                            + bonusBorne(partie, joueur, source);
                    if (score > meilleurScore) {
                        meilleurScore = score;
                        meilleure = ActionJeu.jouer(
                                TypeAction.JOUER_TACTIQUE, ruse, source)
                                .avecCible(cible, destination);
                    }
                }
            }
        }
        return meilleure;
    }
    
    private ActionJeu essayerStratege(Partie partie,
            Joueur joueur, CarteRuse ruse) {
        Joueur adversaire = partie.getAdversaire(joueur);
        ActionJeu meilleure = null;
        int meilleurScore = Integer.MIN_VALUE;
        for (Borne source : ruse.getBornesCibles(partie, joueur)) {
            if (source.estComplete(joueur)
                    && (!source.estComplete(adversaire)
                    || source.peutRevendiquer(joueur, null))) {
                continue;
            }
            for (Carte cible : source.getCartes(joueur)) {
                for (Borne destination : partie.getBornesAccessibles(joueur)) {
                    if (source == destination
                            || destination.getCartes(joueur).size()
                            != destination.getCapaciteParCote() - 1) {
                        continue;
                    }
                    int score = evaluerPose(
                            partie, joueur, cible, destination);
                    if (score > 0 && score > meilleurScore) {
                        meilleurScore = score;
                        meilleure = ActionJeu.jouer(
                                TypeAction.JOUER_TACTIQUE, ruse, source)
                                .avecCible(cible, destination);
                    }
                }
            }
        }
        return meilleure;
    }
    
    private ActionJeu essayerModeCombat(Partie partie,
            Joueur joueur, CarteModeCombat carte) {
        Joueur adversaire = partie.getAdversaire(joueur);
        EvaluateurCombinaison evaluateur =
                new EvaluateurCombinaison();
        for (Borne borne : carte.getBornesCibles(partie, joueur)) {
            if (!borne.estComplete(adversaire)) {
                continue;
            }
            if (carte.getType() == ModeCombat.COMBAT_DE_BOUE
                    && !borne.estComplete(joueur)) {
                return ActionJeu.jouer(
                        TypeAction.JOUER_TACTIQUE, carte, borne);
            }
            if (carte.getType() == ModeCombat.COLIN_MAILLARD
                    && borne.estComplete(joueur)
                    && !borne.peutRevendiquer(joueur, null)) {
                Set<ModeCombat> modes = borne.getModesCombat();
                modes.add(ModeCombat.COLIN_MAILLARD);
                Combinaison mienne = evaluateur.evaluer(
                        borne.getCartes(joueur), modes);
                Combinaison adverse = evaluateur.evaluer(
                        borne.getCartes(adversaire), modes);
                if (evaluateur.comparer(mienne, adverse) > 0) {
                    return ActionJeu.jouer(
                            TypeAction.JOUER_TACTIQUE, carte, borne);
                }
            }
        }
        return null;
    }
    
    private ActionJeu essayerRempart(Partie partie,
            Joueur joueur, CarteRempart carte) {
        Borne cible = null;
        int maxCartes = 0;
        for (Borne borne : carte.getBornesCibles(partie, joueur)) {
            int nombre = borne.getCartes(joueur).size();
            if (nombre > maxCartes) {
                maxCartes = nombre;
                cible = borne;
            }
        }
        return cible == null ? null
                : ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, carte, cible);
    }
    
    private ActionJeu essayerAutresTactiques(
            Partie partie, Joueur joueur) {
        for (Carte carte : joueur.getMain()) {
            if (!partie.peutJouer(joueur, carte)) {
                continue;
            }
            ActionJeu action = null;
            if (carte instanceof CarteRuse) {
                CarteRuse ruse = (CarteRuse) carte;
                if (ruse.getType() == TypeRuse.TRAITRE) {
                    action = essayerTraitre(partie, joueur, ruse);
                } else if (ruse.getType() == TypeRuse.STRATEGE) {
                    action = essayerStratege(partie, joueur, ruse);
                }
            } else if (carte instanceof CarteModeCombat) {
                action = essayerModeCombat(
                        partie, joueur, (CarteModeCombat) carte);
            } else if (carte instanceof CarteRempart) {
                action = essayerRempart(
                        partie, joueur, (CarteRempart) carte);
            }
            if (action != null) {
                return action;
            }
        }
        return null;
    }
}
