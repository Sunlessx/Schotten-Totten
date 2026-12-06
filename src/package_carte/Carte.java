package package_carte;

import java.io.Serializable;

/**
 * Carte du jeu, identifiée par un numéro unique. Deux cartes sont égales si
 * elles ont le même identifiant.
 */
public abstract class Carte implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int id;

    /**
     * Crée une carte.
     *
     * @param id identifiant unique de la carte (strictement positif)
     * @throws IllegalArgumentException si l'identifiant n'est pas strictement positif
     */
    public Carte(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Identifiant invalide");
        }
        this.id = id;
    }

    /**
     * Retourne l'identifiant de la carte.
     *
     * @return l'identifiant de la carte
     */
    public int getId() {
        return id;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Carte)) {
            return false;
        }
        Carte autre = (Carte) obj;
        return id == autre.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public abstract String toString();
}
