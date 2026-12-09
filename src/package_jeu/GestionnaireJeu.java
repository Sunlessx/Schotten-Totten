package package_jeu;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import package_joueur.Joueur;

/**
 * Gestionnaire du jeu (patron de conception Singleton) : point d'accès unique
 * à la partie courante. Il crée les parties, les suspend, les reprend et se
 * charge de leur sauvegarde et de leur chargement.
 */
public final class GestionnaireJeu {

    private static GestionnaireJeu instance;
    private Partie partieCourante;

    private GestionnaireJeu() {
    }

    /**
     * Retourne l'unique instance du gestionnaire. La méthode est synchronisée
     * pour rester correcte si plusieurs threads (vues concurrentes) y
     * accèdent.
     *
     * @return l'instance unique du gestionnaire
     */
    public static synchronized GestionnaireJeu getInstance() {
        if (instance == null) {
            instance = new GestionnaireJeu();
        }
        return instance;
    }

    /**
     * Crée une partie d'une manche sans extensions et la rend courante.
     *
     * @param j1 le premier joueur
     * @param j2 le second joueur
     * @param mode le mode de jeu
     * @return la partie créée, déjà initialisée
     */
    public Partie creerPartie(Joueur j1, Joueur j2, ModePartie mode) {
        return creerPartie(j1, j2, mode, false, 1);
    }

    /**
     * Crée une partie et la rend courante.
     *
     * @param j1 le premier joueur
     * @param j2 le second joueur
     * @param mode le mode de jeu
     * @param extensions {@code true} pour utiliser les cartes d'extension
     * @param nbManches le nombre de manches à jouer
     * @return la partie créée, déjà initialisée
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public Partie creerPartie(Joueur j1, Joueur j2, ModePartie mode,
            boolean extensions, int nbManches) {
        Partie partie = new Partie(j1, j2, mode, extensions, nbManches);
        partie.initialiser();
        partieCourante = partie;
        return partie;
    }

    /**
     * Retourne la partie courante.
     *
     * @return la partie courante, ou {@code null} s'il n'y en a pas
     */
    public Partie getPartieCourante() {
        return partieCourante;
    }

    /**
     * Met la partie courante en pause.
     */
    public void mettreEnPause() {
        if (partieCourante != null) {
            partieCourante.mettreEnPause();
        }
    }

    /**
     * Reprend la partie courante après une pause.
     */
    public void reprendrePartie() {
        if (partieCourante != null) {
            partieCourante.reprendre();
        }
    }

    /**
     * Sauvegarde la partie courante dans un fichier (sérialisation Java).
     *
     * @param chemin le chemin du fichier de sauvegarde
     * @throws IOException si l'écriture du fichier échoue
     * @throws IllegalStateException s'il n'y a pas de partie à sauvegarder
     */
    public void sauvegarderPartie(String chemin) throws IOException {
        if (partieCourante == null) {
            throw new IllegalStateException("Aucune partie à sauvegarder");
        }
        try (ObjectOutputStream sortie =
                new ObjectOutputStream(new FileOutputStream(chemin))) {
            sortie.writeObject(partieCourante);
        }
    }

    /**
     * Charge une partie sauvegardée et la rend courante.
     *
     * @param chemin le chemin du fichier de sauvegarde
     * @return la partie chargée
     * @throws IOException si la lecture du fichier échoue
     * @throws ClassNotFoundException si le fichier ne contient pas une partie
     */
    public Partie chargerPartie(String chemin) throws IOException, ClassNotFoundException {
        try (ObjectInputStream entree =
                new ObjectInputStream(new FileInputStream(chemin))) {
            Object lu = entree.readObject();
            if (!(lu instanceof Partie)) {
                throw new ClassNotFoundException("Le fichier ne contient pas une partie");
            }
            partieCourante = (Partie) lu;
            return partieCourante;
        }
    }
}
