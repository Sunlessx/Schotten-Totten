package package_combinaison;

/**
 * Types de combinaisons, de la plus forte à la plus faible. L'ordre de
 * déclaration est utilisé pour comparer deux combinaisons : ne pas le
 * modifier.
 */
public enum TypeCombinaison {

    /** Cartes de même couleur et de valeurs successives. */
    SUITE_COULEUR,

    /** Cartes de même valeur. */
    BRELAN,

    /** Cartes de même couleur. */
    COULEUR,

    /** Cartes de valeurs successives. */
    SUITE,

    /** Cartes quelconques : seule la somme compte. */
    SOMME
}
