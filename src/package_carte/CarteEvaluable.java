package package_carte;

/**
 * Carte qui peut être posée devant une borne et participer à une combinaison :
 * elle possède une couleur et une valeur.
 */
public interface CarteEvaluable {

    /**
     * Retourne la couleur de la carte.
     *
     * @return la couleur, ou {@code null} pour une troupe d'élite non configurée
     */
    Couleur getCouleur();

    /**
     * Retourne la valeur de la carte.
     *
     * @return la valeur de la carte
     */
    int getValeur();
}
