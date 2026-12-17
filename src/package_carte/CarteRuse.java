package package_carte;

import java.util.ArrayList;
import java.util.List;

import package_jeu.CoupInvalideException;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;

/**
 * Carte Tactique « ruse » : son effet est réalisé puis la carte est placée
 * dans la défausse.
 */
public class CarteRuse extends CarteTactique {

    private static final long serialVersionUID = 1L;
    private final TypeRuse type;

    /**
     * Crée une carte ruse.
     *
     * @param id identifiant unique de la carte
     * @param type type de la ruse
     */
    public CarteRuse(int id, TypeRuse type) {
        super(id, getNomType(type));
        this.type = type;
    }

    private static String getNomType(TypeRuse type) {
        if (type == null) {
            throw new IllegalArgumentException("Type invalide");
        }

        switch (type) {
            case CHASSEUR_DE_TETE:
                return "Chasseur de tête";
            case STRATEGE:
                return "Stratège";
            case BANSHEE:
                return "Banshee";
            case TRAITRE:
                return "Traître";
            case RAVITAILLEMENT:
                return "Ravitaillement";
            default:
                throw new IllegalArgumentException("Type inconnu");
        }
    }

    /**
     * Retourne le type de la ruse.
     *
     * @return le type de la ruse
     */
    public TypeRuse getType() {
        return type;
    }

    @Override
    public String getDescription() {
        switch (type) {
            case CHASSEUR_DE_TETE:
                return "Piochez 3 cartes (dans une ou deux pioches) puis "
                        + "remettez 2 cartes de votre main sous leur pioche.";
            case STRATEGE:
                return "Déplacez une de vos cartes posées vers une autre borne "
                        + "non revendiquée, ou défaussez-la.";
            case BANSHEE:
                return "Défaussez une carte posée par l'adversaire sur une "
                        + "borne non revendiquée.";
            case TRAITRE:
                return "Prenez une carte Clan adverse sur une borne non "
                        + "revendiquée et posez-la de votre côté.";
            case RAVITAILLEMENT:
                return "Piochez immédiatement 2 cartes Clan. "
                        + "Cette carte autorise le dépassement de la limite "
                        + "habituelle de cartes en main.";
            default:
                return "";
        }
    }

    @Override
    public List<Borne> getBornesCibles(Partie p, Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        Joueur adversaire = p.getAdversaire(j);

        for (Borne b : p.getPlateau().getBornes()) {
            if (b.estRevendiquee()) {
                continue;
            }
            switch (type) {
                case STRATEGE:
                    if (!b.getCartes(j).isEmpty()) {
                        bornes.add(b);
                    }
                    break;
                case BANSHEE:
                    if (!b.getCartes(adversaire).isEmpty()
                            && !b.estProtegee(adversaire)) {
                        bornes.add(b);
                    }
                    break;
                case TRAITRE:
                    if (contientCarteClan(b.getCartes(adversaire))
                            && !b.estProtegee(adversaire)) {
                        bornes.add(b);
                    }
                    break;
                default:
                    break;
            }
        }

        if (type == TypeRuse.TRAITRE && p.getBornesAccessibles(j).isEmpty()) {
            bornes.clear();
        }
        return bornes;
    }

    private boolean contientCarteClan(List<Carte> cartes) {
        for (Carte c : cartes) {
            if (c instanceof CarteClan) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean peutEtreJouee(Partie p, Joueur j) {
        switch (type) {
            case CHASSEUR_DE_TETE:
                return p.getPiocheClan().getNombreCartes()
                        + p.getPiocheTactique().getNombreCartes()
                        >= Partie.NB_PIOCHES_CHASSEUR;
            case RAVITAILLEMENT:
                return !p.getPiocheClan().estVide();
            default:
                return super.peutEtreJouee(p, j);
        }
    }

    @Override
    public void appliquerEffet(Partie p, Joueur j, ActionJeu action)
            throws CoupInvalideException {
        switch (type) {
            case CHASSEUR_DE_TETE:
                p.appliquerChasseurDeTete(j, action.getSourcesPioche());
                break;
            case RAVITAILLEMENT:
                p.appliquerRavitaillement(j);
                break;
            case STRATEGE:
                verifierBorneCible(p, j, action);
                p.appliquerStratege(j, action.getBorne(), action.getCarteCible(),
                        action.getBorneDestination());
                break;
            case BANSHEE:
                verifierBorneCible(p, j, action);
                p.appliquerBanshee(j, action.getBorne(), action.getCarteCible());
                break;
            case TRAITRE:
                verifierBorneCible(p, j, action);
                p.appliquerTraitre(j, action.getBorne(), action.getCarteCible(),
                        action.getBorneDestination());
                break;
            default:
                throw new CoupInvalideException("Ruse inconnue.");
        }
        p.defausser(this);
    }

    private void verifierBorneCible(Partie p, Joueur j, ActionJeu action)
            throws CoupInvalideException {
        Borne borne = action.getBorne();
        if (borne == null || !getBornesCibles(p, j).contains(borne)) {
            throw new CoupInvalideException(
                    "Cette ruse ne peut pas cibler cette borne.");
        }
    }
}
