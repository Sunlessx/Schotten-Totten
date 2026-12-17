package package_console;

import java.util.List;

import package_carte.Carte;
import package_carte.CarteModeCombat;
import package_carte.CarteTactique;
import package_jeu.Partie;
import package_joueur.Joueur;
import package_joueur.JoueurVirtuel;
import package_plateau.Borne;
import package_plateau.ModeCombat;

/**
 * Vue en ligne de commande : elle affiche l'état de la partie sur la sortie
 * standard. Elle ne modifie jamais la partie.
 */
public class VueConsole {

    private static final String SEPARATEUR = "=".repeat(100);
    private static final int LARGEUR_COTE = 36;
    private static final int LARGEUR_BORNE = 26;

    /**
     * Crée une vue console.
     */
    public VueConsole() {
    }

    /**
     * Affiche un message suivi d'un retour à la ligne.
     *
     * @param message le message à afficher
     */
    public void afficher(String message) {
        System.out.println(message);
    }

    /**
     * Affiche un message d'erreur.
     *
     * @param message le message à afficher
     */
    public void afficherErreur(String message) {
        System.out.println("  /!\\ " + message);
    }

    /**
     * Affiche le titre du jeu.
     */
    public void afficherTitre() {
        afficher(SEPARATEUR);
        afficher("                              SCHOTTEN TOTTEN");
        afficher(SEPARATEUR);
    }

    /**
     * Affiche le plateau, les scores et l'état des pioches.
     *
     * @param partie la partie en cours
     */
    public void afficherPlateau(Partie partie) {
        Joueur j1 = partie.getJoueur1();
        Joueur j2 = partie.getJoueur2();

        afficher("");
        afficher(SEPARATEUR);
        afficher(String.format(" Manche %d/%d  |  %s : %d pt(s)  |  %s : %d pt(s)",
                partie.getMancheCourante(), partie.getNbManches(),
                j1.getNom(), partie.getScore(j1), j2.getNom(), partie.getScore(j2)));
        String piocheTactique = partie.getPiocheTactique() == null
                ? "aucune" : String.valueOf(partie.getPiocheTactique().getNombreCartes());
        afficher(String.format(" Pioche Clan : %d  |  Pioche Tactique : %s  |  Défausse : %d carte(s)",
                partie.getPiocheClan().getNombreCartes(), piocheTactique,
                partie.getDefausse().size()));
        afficher(SEPARATEUR);
        afficher(String.format(" %-3s| %-" + LARGEUR_COTE + "s| %-" + LARGEUR_BORNE + "s| %-"
                + LARGEUR_COTE + "s", "No", nomColonne(j1), "Borne", nomColonne(j2)));
        afficher("-".repeat(100));
        for (Borne b : partie.getPlateau().getBornes()) {
            afficher(String.format(" %-3d| %-" + LARGEUR_COTE + "s| %-" + LARGEUR_BORNE + "s| %-"
                    + LARGEUR_COTE + "s", b.getNumero(), decrireCartes(b, j1),
                    decrireEtat(b), decrireCartes(b, j2)));
        }
        afficher(SEPARATEUR);
        afficher(" Légende : [CM] Colin-Maillard, [Boue] Combat de boue (4 cartes), "
                + "[Rempart:x] cartes de x protégées");
        afficher(" Au tour de : " + partie.getJoueurCourant().getNom());
    }

    private String nomColonne(Joueur j) {
        String nom = j.getNom() + (j instanceof JoueurVirtuel ? " (virtuel)" : "");
        if (nom.length() > LARGEUR_COTE - 1) {
            return nom.substring(0, LARGEUR_COTE - 1);
        }
        return nom;
    }

    private String decrireCartes(Borne b, Joueur j) {
        StringBuilder sb = new StringBuilder();
        List<Carte> cartes = b.getCartes(j);
        for (int i = 0; i < b.getCapaciteParCote(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(i < cartes.size() ? cartes.get(i).toString() : "-");
        }
        return sb.toString();
    }

    private String decrireEtat(Borne b) {
        StringBuilder sb = new StringBuilder();
        if (b.estRevendiquee()) {
            sb.append("à ").append(b.getProprietaire().getNom());
        } else {
            sb.append("libre");
        }
        for (CarteModeCombat c : b.getCartesModeCombat()) {
            sb.append(c.getType() == ModeCombat.COLIN_MAILLARD ? " [CM]" : " [Boue]");
        }
        if (b.getCoteProtege() != null) {
            sb.append(" [Rempart:").append(b.getCoteProtege().getNom()).append("]");
        }
        return sb.toString();
    }

    /**
     * Affiche la main d'un joueur, une carte par ligne avec son numéro.
     *
     * @param partie la partie en cours
     * @param joueur le joueur dont on affiche la main
     */
    public void afficherMain(Partie partie, Joueur joueur) {
        afficher("");
        afficher(" Main de " + joueur.getNom() + " (" + joueur.getMain().size() + " cartes) :");
        int numero = 1;
        for (Carte c : joueur.getMain()) {
            String ligne = String.format("   %d) %s", numero++, c);
            if (c instanceof CarteTactique) {
                ligne += "  -  " + ((CarteTactique) c).getDescription();
            }
            afficher(ligne);
        }
    }

    /**
     * Affiche le contenu de la défausse.
     *
     * @param partie la partie en cours
     */
    public void afficherDefausse(Partie partie) {
        if (partie.getDefausse().isEmpty()) {
            afficher(" La défausse est vide.");
            return;
        }
        afficher(" Défausse (" + partie.getDefausse().size() + " carte(s)) :");
        for (Carte c : partie.getDefausse()) {
            afficher("   - " + c);
        }
    }

    /**
     * Affiche le résultat d'une manche.
     *
     * @param partie la partie en cours
     */
    public void afficherFinManche(Partie partie) {
        afficher("");
        afficher(SEPARATEUR);
        afficher(" FIN DE LA MANCHE " + partie.getMancheCourante());
        Joueur gagnant = partie.getGagnantManche();
        if (gagnant == null) {
            afficher(" Manche nulle : personne ne remporte les " + Partie.POINTS_VICTOIRE
                    + " points de victoire.");
        } else {
            afficher(" Vainqueur de la manche : " + gagnant.getNom() + " (+"
                    + Partie.POINTS_VICTOIRE + " points)");
        }
        afficherScores(partie);
        afficher(SEPARATEUR);
    }

    /**
     * Affiche le résultat final de la partie.
     *
     * @param partie la partie terminée
     */
    public void afficherFinPartie(Partie partie) {
        afficher("");
        afficher(" FIN DE LA PARTIE");
        Joueur gagnant = partie.getGagnantPartie();
        if (gagnant == null) {
            afficher(" Égalité parfaite !");
        } else {
            afficher(" Le vainqueur est " + gagnant.getNom() + " !");
        }
        afficherScores(partie);
    }

    private void afficherScores(Partie partie) {
        afficher(" Scores : " + partie.getJoueur1().getNom() + " = "
                + partie.getScore(partie.getJoueur1()) + " pt(s), "
                + partie.getJoueur2().getNom() + " = "
                + partie.getScore(partie.getJoueur2()) + " pt(s)");
    }
}
