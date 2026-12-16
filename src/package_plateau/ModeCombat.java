package package_plateau;

/**
 * Mode de combat posé sur une borne par une carte Tactique. Une borne sans
 * mode de combat suit les règles normales : trois cartes par côté et
 * combinaisons.
 */
public enum ModeCombat {

    /** Seule la somme des valeurs des cartes compte. */
    COLIN_MAILLARD,

    /** Quatre cartes sont nécessaires de chaque côté. */
    COMBAT_DE_BOUE
}
