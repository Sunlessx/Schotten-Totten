package package_jeu;

/**
 * États possibles d'une partie.
 */
public enum EtatPartie {

    /** La partie se déroule normalement. */
    EN_COURS,

    /** La partie est suspendue (elle peut être sauvegardée ou reprise). */
    EN_PAUSE,

    /** Toutes les manches ont été jouées. */
    TERMINEE
}
