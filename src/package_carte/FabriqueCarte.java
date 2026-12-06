package package_carte;

import package_plateau.ModeCombat;

/**
 * Fabrique (patron de conception Fabrique) qui crée les pioches du jeu.
 *
 * <p>Les identifiants des cartes sont uniques dans toute la partie :
 * 1 à 54 pour les cartes Clan, 55 à 64 pour les cartes Tactique de base et
 * 65 à 67 pour les cartes d'extension.</p>
 */
public final class FabriqueCarte {

    private static final int ID_PREMIERE_CARTE_CLAN = 1;
    private static final int ID_PREMIERE_CARTE_TACTIQUE = 55;
    private static final int VALEUR_MAX_CLAN = 9;

    private FabriqueCarte() {
    }

    /**
     * Crée et mélange la pioche des 54 cartes Clan (6 couleurs, valeurs 1 à 9).
     *
     * @return la pioche Clan mélangée
     */
    public static Pioche creerPiocheClan() {
        Pioche pioche = new Pioche();
        int id = ID_PREMIERE_CARTE_CLAN;

        for (Couleur couleur : Couleur.values()) {
            for (int valeur = 1; valeur <= VALEUR_MAX_CLAN; valeur++) {
                pioche.ajouterCarte(new CarteClan(id++, couleur, valeur));
            }
        }

        pioche.melanger();
        return pioche;
    }

    /**
     * Crée et mélange la pioche des cartes Tactique : les 10 cartes de la
     * variante tactique, plus les 3 cartes d'extension si demandé.
     *
     * @param extensions {@code true} pour ajouter les cartes d'extension
     * @return la pioche Tactique mélangée
     */
    public static Pioche creerPiocheTactique(boolean extensions) {
        Pioche pioche = new Pioche();
        int id = ID_PREMIERE_CARTE_TACTIQUE;

        // Troupes d'élite
        pioche.ajouterCarte(new TroupeElite(id++, TypeTroupeElite.JOKER));
        pioche.ajouterCarte(new TroupeElite(id++, TypeTroupeElite.JOKER));
        pioche.ajouterCarte(new TroupeElite(id++, TypeTroupeElite.ESPION));
        pioche.ajouterCarte(new TroupeElite(id++, TypeTroupeElite.PORTE_BOUCLIER));

        // Modes de combat
        pioche.ajouterCarte(new CarteModeCombat(id++, ModeCombat.COLIN_MAILLARD));
        pioche.ajouterCarte(new CarteModeCombat(id++, ModeCombat.COMBAT_DE_BOUE));

        // Ruses
        pioche.ajouterCarte(new CarteRuse(id++, TypeRuse.CHASSEUR_DE_TETE));
        pioche.ajouterCarte(new CarteRuse(id++, TypeRuse.STRATEGE));
        pioche.ajouterCarte(new CarteRuse(id++, TypeRuse.BANSHEE));
        pioche.ajouterCarte(new CarteRuse(id++, TypeRuse.TRAITRE));

        if (extensions) {
            pioche.ajouterCarte(new TroupeElite(id++, TypeTroupeElite.MERCENAIRE));
            pioche.ajouterCarte(new CarteRempart(id++));
            pioche.ajouterCarte(new CarteRuse(id++, TypeRuse.RAVITAILLEMENT));
        }

        pioche.melanger();
        return pioche;
    }
}
