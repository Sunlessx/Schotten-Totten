package package_combinaison;

/**
 * Résultat de l'évaluation des cartes d'un joueur sur une borne : un type de
 * combinaison et la somme des valeurs des cartes.
 */
public class Combinaison {

    private final TypeCombinaison type;
    private final int somme;

    /**
     * Crée une combinaison.
     *
     * @param type le type de la combinaison
     * @param somme la somme des valeurs des cartes
     */
    public Combinaison(TypeCombinaison type, int somme) {
        this.type = type;
        this.somme = somme;
    }

    /**
     * Retourne le type de la combinaison.
     *
     * @return le type de la combinaison
     */
    public TypeCombinaison getType() {
        return type;
    }

    /**
     * Retourne la somme des valeurs des cartes.
     *
     * @return la somme des valeurs
     */
    public int getSomme() {
        return somme;
    }

    @Override
    public String toString() {
        return type + " (somme = " + somme + ")";
    }
}
