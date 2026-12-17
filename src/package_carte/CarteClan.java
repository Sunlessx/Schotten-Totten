package package_carte;

/**
 * Carte Clan : une couleur parmi six et une force de 1 à 9.
 */
public class CarteClan extends Carte implements CarteEvaluable {

    private static final long serialVersionUID = 1L;
    private final Couleur couleur;
    private final int valeur;

    /**
     * Crée une carte Clan.
     *
     * @param id identifiant unique de la carte
     * @param couleur couleur de la carte
     * @param valeur force de la carte, entre 1 et 9
     * @throws IllegalArgumentException si la couleur ou la valeur est invalide
     */
    public CarteClan(int id, Couleur couleur, int valeur) {
        super(id);

        if (couleur == null) {
            throw new IllegalArgumentException("Couleur invalide");
        }
        if (valeur < 1 || valeur > 9) {
            throw new IllegalArgumentException("Valeur invalide");
        }

        this.couleur = couleur;
        this.valeur = valeur;
    }

    @Override
    public Couleur getCouleur() {
        return couleur;
    }

    @Override
    public int getValeur() {
        return valeur;
    }

    @Override
    public String toString() {
        return couleur + " " + valeur;
    }
}
