package package_joueur;

/**
 * Types d'actions qu'un joueur peut réaliser à son tour.
 */
public enum TypeAction {

    /** Poser une carte Clan devant une borne. */
    POSER_CARTE,

    /** Jouer une carte Tactique (troupe d'élite, mode de combat, ruse, ...). */
    JOUER_TACTIQUE,

    /** Ne jouer aucune carte pendant ce tour. */
    PASSER
}
