package package_carte;

import java.util.ArrayList;
import java.util.List;

import package_jeu.CoupInvalideException;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;

/**
 * Troupe d'élite : une carte Tactique qui se joue comme une carte Clan dont
 * la couleur et/ou la valeur sont choisies au moment de la revendication.
 *
 * <p>L'évaluateur de combinaisons choisit automatiquement la meilleure
 * couleur et la meilleure valeur possibles parmi
 * {@link #getValeursPossibles()}.</p>
 */
public class TroupeElite extends CarteTactique implements CarteEvaluable {

    private static final long serialVersionUID = 1L;
    private final TypeTroupeElite type;
    private Couleur couleurChoisie;
    private int valeurChoisie;

    /**
     * Crée une troupe d'élite.
     *
     * @param id identifiant unique de la carte
     * @param type type de la troupe
     */
    public TroupeElite(int id, TypeTroupeElite type) {
        super(id, getNomType(type));
        this.type = type;
        this.couleurChoisie = null;
        this.valeurChoisie = (type == TypeTroupeElite.ESPION) ? 7 : 0;
    }

    private static String getNomType(TypeTroupeElite type) {
        if (type == null) {
            throw new IllegalArgumentException("Type invalide");
        }

        switch (type) {
            case JOKER:
                return "Joker";
            case ESPION:
                return "Espion";
            case PORTE_BOUCLIER:
                return "Porte-bouclier";
            case MERCENAIRE:
                return "Mercenaire";
            default:
                throw new IllegalArgumentException("Type inconnu");
        }
    }

    /**
     * Indique si une carte est un Joker.
     *
     * @param c la carte testée
     * @return {@code true} si la carte est une troupe d'élite de type Joker
     */
    public static boolean estJoker(Carte c) {
        return c instanceof TroupeElite
                && ((TroupeElite) c).getType() == TypeTroupeElite.JOKER;
    }

    /**
     * Retourne le type de la troupe.
     *
     * @return le type de la troupe
     */
    public TypeTroupeElite getType() {
        return type;
    }

    @Override
    public Couleur getCouleur() {
        return couleurChoisie;
    }

    @Override
    public int getValeur() {
        return valeurChoisie;
    }

    /**
     * Fixe la couleur de la troupe.
     *
     * @param couleur la couleur choisie
     * @throws IllegalArgumentException si la couleur est nulle
     */
    public void choisirCouleur(Couleur couleur) {
        if (couleur == null) {
            throw new IllegalArgumentException("Couleur invalide");
        }
        couleurChoisie = couleur;
    }

    /**
     * Fixe la valeur de la troupe.
     *
     * @param valeur la valeur choisie
     * @throws IllegalArgumentException si la valeur n'est pas autorisée pour
     *         ce type de troupe
     */
    public void choisirValeur(int valeur) {
        if (!valeurAutorisee(valeur)) {
            throw new IllegalArgumentException("Valeur non autorisée");
        }
        valeurChoisie = valeur;
    }

    /**
     * Retourne les valeurs que peut prendre cette troupe.
     *
     * @return les valeurs possibles
     */
    public int[] getValeursPossibles() {
        switch (type) {
            case JOKER:
                return new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9};
            case ESPION:
                return new int[] {7};
            case PORTE_BOUCLIER:
                return new int[] {1, 2, 3};
            case MERCENAIRE:
                return new int[] {4, 5, 6};
            default:
                throw new IllegalStateException("Type de troupe inconnu");
        }
    }

    /**
     * Indique si une valeur est autorisée pour ce type de troupe.
     *
     * @param valeur la valeur testée
     * @return {@code true} si la valeur est autorisée
     */
    private boolean valeurAutorisee(int valeur) {
        for (int possible : getValeursPossibles()) {
            if (possible == valeur) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indique si la couleur et la valeur de la troupe ont été fixées.
     *
     * @return {@code true} si la troupe est configurée
     */
    public boolean estConfiguree() {
        return couleurChoisie != null && valeurAutorisee(valeurChoisie);
    }

    @Override
    public String getDescription() {
        switch (type) {
            case JOKER:
                return "Carte Clan de couleur et de valeur (1 à 9) au choix. "
                        + "Un seul Joker par joueur : le second reste en main.";
            case ESPION:
                return "Carte Clan de valeur 7 et de couleur au choix.";
            case PORTE_BOUCLIER:
                return "Carte Clan de valeur 1, 2 ou 3 et de couleur au choix.";
            case MERCENAIRE:
                return "Carte Clan de valeur 4, 5 ou 6 et de couleur au choix.";
            default:
                return "";
        }
    }

    @Override
    public List<Borne> getBornesCibles(Partie p, Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        if (type == TypeTroupeElite.JOKER && j.aDejaJoueJoker()) {
            return bornes;
        }
        for (Borne b : p.getPlateau().getBornes()) {
            if (b.peutRecevoir(j)) {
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
                    "Cette troupe d'élite ne peut pas être posée sur cette borne.");
        }
        borne.poser(this, j);
        if (type == TypeTroupeElite.JOKER) {
            j.enregistrerJokerJoue();
        }
    }

    @Override
    public String toString() {
        if (estConfiguree()) {
            return getNom() + " (" + couleurChoisie + " " + valeurChoisie + ")";
        }
        return getNom();
    }
}
