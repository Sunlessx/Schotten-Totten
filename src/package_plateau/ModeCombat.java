package package_plateau;

/**
 * Mode de combat posé sur une borne par une carte Tactique. Sans carte de mode
 * de combat, la borne suit les règles normales.
 */
public enum ModeCombat {

    /** Seule la somme des valeurs des cartes compte. */
    COLIN_MAILLARD,

    /** Quatre cartes sont nécessaires de chaque côté. */
    COMBAT_DE_BOUE
}
