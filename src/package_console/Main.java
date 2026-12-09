package package_console;

/**
 * Point d'entrée de l'application : lance Schotten Totten en ligne de
 * commande.
 */
public final class Main {

    private Main() {
    }

    /**
     * Démarre le jeu.
     *
     * @param args arguments de la ligne de commande (non utilisés)
     */
    public static void main(String[] args) {
        new ControleurConsole().lancer();
    }
}
