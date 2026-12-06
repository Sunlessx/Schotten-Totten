package package_carte;

/**
 * Types de ruses : des cartes Tactique dont l'effet est réalisé puis qui
 * sont placées dans la défausse.
 */
public enum TypeRuse {

    /** Piocher trois cartes puis remettre deux cartes sous les pioches. */
    CHASSEUR_DE_TETE,

    /** Déplacer ou défausser une de ses cartes posées. */
    STRATEGE,

    /** Défausser une carte posée par l'adversaire. */
    BANSHEE,

    /** Voler une carte Clan posée par l'adversaire. */
    TRAITRE,

    /** Extension : piocher immédiatement deux cartes Clan. */
    RAVITAILLEMENT
}
