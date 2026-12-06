package package_carte;

/**
 * Types de troupes d'élite : des cartes Tactique qui se jouent comme une
 * carte Clan.
 */
public enum TypeTroupeElite {

    /** Carte Clan de couleur et de valeur (1 à 9) au choix. */
    JOKER,

    /** Carte Clan de valeur 7 et de couleur au choix. */
    ESPION,

    /** Carte Clan de valeur 1, 2 ou 3 et de couleur au choix. */
    PORTE_BOUCLIER,

    /** Extension : carte Clan de valeur 4, 5 ou 6 et de couleur au choix. */
    MERCENAIRE
}
