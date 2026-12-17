package package_console;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import package_carte.Carte;
import package_carte.CarteClan;
import package_carte.CarteRuse;
import package_carte.CarteTactique;
import package_carte.Couleur;
import package_carte.TroupeElite;
import package_carte.TypePioche;
import package_jeu.CoupInvalideException;
import package_jeu.EtatPartie;
import package_jeu.GestionnaireJeu;
import package_jeu.ModePartie;
import package_jeu.Partie;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_joueur.JoueurHumain;
import package_joueur.JoueurVirtuel;
import package_joueur.Strategie;
import package_joueur.StrategieDefensive;
import package_joueur.StrategieSimple;
import package_joueur.TypeAction;
import package_plateau.Borne;

/**
 * Contrôleur de l'interface en ligne de commande : il lit les choix des
 * joueurs humains au clavier, fait jouer les joueurs virtuels grâce à leur
 * stratégie et transmet le tout à la {@link Partie}. Toutes les règles du jeu
 * sont appliquées par la partie, jamais par ce contrôleur.
 */
public class ControleurConsole {

    private static final String FICHIER_PAR_DEFAUT = "sauvegarde.ser";
    private static final int NB_MANCHES_MAX = 9;

    private final Scanner entree;
    private final VueConsole vue;
    private final GestionnaireJeu gestionnaire;

    /**
     * Exception levée lorsque le flux d'entrée est fermé (fin de saisie).
     */
    private static final class FinSaisieException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    /**
     * Crée un contrôleur qui lit sur l'entrée standard.
     */
    public ControleurConsole() {
        this.entree = new Scanner(System.in, getEncodageEntree());
        this.vue = new VueConsole();
        this.gestionnaire = GestionnaireJeu.getInstance();
    }

    private static Charset getEncodageEntree() {
        String nom = System.getProperty("stdin.encoding");
        if (nom != null) {
            try {
                return Charset.forName(nom);
            } catch (IllegalArgumentException e) {
                return Charset.defaultCharset();
            }
        }
        return Charset.defaultCharset();
    }

    /**
     * Lance le menu principal du jeu.
     */
    public void lancer() {
        vue.afficherTitre();
        try {
            boolean continuer = true;
            while (continuer) {
                vue.afficher("");
                vue.afficher(" 1. Nouvelle partie");
                vue.afficher(" 2. Charger une partie");
                vue.afficher(" 3. Quitter");
                int choix = lireEntier("Votre choix : ", 1, 3);
                switch (choix) {
                    case 1:
                        nouvellePartie();
                        break;
                    case 2:
                        chargerPartie();
                        break;
                    default:
                        continuer = false;
                        break;
                }
            }
        } catch (FinSaisieException e) {
            vue.afficher("");
            vue.afficher("Fin de la saisie.");
        }
        vue.afficher("Au revoir !");
    }

    private void nouvellePartie() {
        boolean tactique = lireOuiNon("Jouer avec la variante tactique ?");
        ModePartie mode = tactique ? ModePartie.TACTIQUE : ModePartie.BASE;
        boolean extensions = false;
        if (tactique) {
            extensions = lireOuiNon("Intégrer les cartes d'extension "
                    + "(Mercenaire, Rempart, Ravitaillement) ?");
        }
        int nbManches = lireEntier("Nombre de manches à jouer (1 à "
                + NB_MANCHES_MAX + ") : ", 1, NB_MANCHES_MAX);

        Joueur j1 = creerJoueur(1, null);
        Joueur j2 = creerJoueur(2, j1.getNom());

        Partie partie = gestionnaire.creerPartie(j1, j2, mode, extensions, nbManches);
        vue.afficher("");
        vue.afficher(partie.getJoueurCourant().getNom() + " commence la partie.");
        jouerPartie(partie);
    }

    private Joueur creerJoueur(int numero, String nomDejaPris) {
        int type = lireEntier("Joueur " + numero + " : 1 = humain, 2 = virtuel : ", 1, 2);
        String defaut = (type == 1 ? "Joueur " : "Ordi ") + numero;
        String nom = lireLigne("Nom du joueur " + numero + " (Entrée = " + defaut + ") : ").trim();
        if (nom.isEmpty()) {
            nom = defaut;
        }
        if (nom.equalsIgnoreCase(nomDejaPris)) {
            nom = nom + " (" + numero + ")";
        }
        if (type == 1) {
            return new JoueurHumain(nom);
        }
        int strategie = lireEntier("Stratégie de " + nom
                + " : 1 = simple, 2 = défensive, 3 = adaptative : ", 1, 3);
        if (strategie == 1) {
            return new JoueurVirtuel(nom, new StrategieSimple());
        }
        if (strategie == 2) {
            return new JoueurVirtuel(nom, new StrategieDefensive());
        }
        return new JoueurVirtuel(nom, new StrategieSimple(), true);
    }

    private void chargerPartie() {
        String chemin = lireNomFichier();
        try {
            Partie partie = gestionnaire.chargerPartie(chemin);
            gestionnaire.reprendrePartie();
            vue.afficher("Partie chargée depuis " + chemin + ".");
            jouerPartie(partie);
        } catch (IOException | ClassNotFoundException e) {
            vue.afficherErreur("Chargement impossible : " + e.getMessage());
        }
    }

    private boolean sauvegarder() {
        String chemin = lireNomFichier();
        try {
            gestionnaire.sauvegarderPartie(chemin);
            vue.afficher("Partie sauvegardée dans " + chemin + ".");
            return true;
        } catch (IOException e) {
            vue.afficherErreur("Sauvegarde impossible : " + e.getMessage());
            return false;
        }
    }

    private String lireNomFichier() {
        String chemin = lireLigne("Nom du fichier (Entrée = " + FICHIER_PAR_DEFAUT + ") : ").trim();
        return chemin.isEmpty() ? FICHIER_PAR_DEFAUT : chemin;
    }

    /**
     * Affiche le menu de pause.
     *
     * @param partie la partie mise en pause
     * @return {@code false} si le joueur veut quitter la partie
     */
    private boolean menuPause(Partie partie) {
        gestionnaire.mettreEnPause();
        while (partie.getEtat() == EtatPartie.EN_PAUSE) {
            vue.afficher("");
            vue.afficher(" --- PAUSE ---");
            vue.afficher(" 1. Reprendre la partie");
            vue.afficher(" 2. Sauvegarder la partie");
            vue.afficher(" 3. Sauvegarder et quitter");
            vue.afficher(" 4. Quitter sans sauvegarder");
            int choix = lireEntier("Votre choix : ", 1, 4);
            if (choix == 1) {
                gestionnaire.reprendrePartie();
            } else if (choix == 2) {
                sauvegarder();
            } else if (choix == 3) {
                if (sauvegarder()) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    private void jouerPartie(Partie partie) {
        boolean continuer = true;
        while (continuer) {
            if (partie.isMancheTerminee()) {
                vue.afficherFinManche(partie);
                if (partie.getEtat() == EtatPartie.TERMINEE) {
                    vue.afficherFinPartie(partie);
                    continuer = false;
                } else {
                    lireLigne("Appuyez sur Entrée pour lancer la manche suivante...");
                    try {
                        partie.nouvelleManche();
                    } catch (CoupInvalideException e) {
                        vue.afficherErreur(e.getMessage());
                        continuer = false;
                    }
                }
            } else {
                continuer = jouerTour(partie);
            }
        }
    }

    /**
     * Joue un tour complet.
     *
     * @param partie la partie en cours
     * @return {@code false} si la partie doit s'arrêter (le joueur quitte)
     */
    private boolean jouerTour(Partie partie) {
        Joueur joueur = partie.getJoueurCourant();
        vue.afficherPlateau(partie);
        try {
            if (joueur instanceof JoueurVirtuel) {
                jouerTourVirtuel(partie, (JoueurVirtuel) joueur);
                return true;
            }
            return jouerTourHumain(partie, joueur);
        } catch (CoupInvalideException e) {
            vue.afficherErreur("Erreur inattendue : " + e.getMessage());
            return false;
        }
    }

    private void jouerTourVirtuel(Partie partie, JoueurVirtuel joueur)
            throws CoupInvalideException {
        Strategie ancienneStrategie = joueur.getStrategie();
        ActionJeu action = joueur.choisirAction(partie);
        if (ancienneStrategie != joueur.getStrategie()) {
            if (joueur.getStrategie() instanceof StrategieDefensive) {
                vue.afficher(joueur.getNom()
                        + " adopte une stratégie défensive.");
            } else {
                vue.afficher(joueur.getNom()
                        + " adopte une stratégie simple.");
            }
        }

        partie.jouerAction(action);
        vue.afficher(joueur.getNom() + " " + action + ".");

        while (partie.getNbRemisesEnAttente() > 0) {
            Carte carte = joueur.choisirCarteARemettre();
            partie.remettreSousPioche(carte);
            vue.afficher(joueur.getNom()
                    + " remet une carte sous sa pioche.");
        }

        for (Borne borne : joueur.choisirRevendications(partie)) {
            if (partie.revendiquerBorne(borne)) {
                vue.afficher(joueur.getNom() + " revendique la borne " + borne.getNumero() + " !");
            }
            if (partie.isMancheTerminee()) {
                return;
            }
        }

        TypePioche pioche = joueur.choisirPioche(partie);
        if (pioche != null) {
            partie.piocher(pioche);
            vue.afficher(joueur.getNom() + " pioche une carte "
                    + (pioche == TypePioche.CLAN ? "Clan" : "Tactique") + ".");
        }
        partie.changerJoueur();
    }

    private boolean jouerTourHumain(Partie partie, Joueur joueur)
            throws CoupInvalideException {
        if (!(partie.getAdversaire(joueur) instanceof JoueurVirtuel)) {
            lireLigne("Au tour de " + joueur.getNom()
                    + ". Appuyez sur Entrée quand vous êtes prêt...");
            vue.afficherPlateau(partie);
        }

        ActionJeu action = demanderAction(partie, joueur);
        if (action == null) {
            return false;
        }
        vue.afficher(joueur.getNom() + " " + action + ".");

        demanderRevendications(partie, joueur);
        if (partie.isMancheTerminee()) {
            return true;
        }
        demanderPioche(partie);
        partie.changerJoueur();
        return true;
    }

    /**
     * Revendique une borne. Le joueur choisit d'abord la couleur et la valeur
     * de ses troupes d'élite, puis l'adversaire humain choisit celles des
     * siennes. Ces choix sont définitifs, même si la revendication échoue. Les
     * troupes d'un joueur virtuel prennent leur meilleure valeur.
     */
    private boolean revendiquerAvecChoix(Partie partie, Joueur joueur, Borne borne)
            throws CoupInvalideException {
        configurerTroupes(borne.getCartes(joueur));
        Joueur adversaire = partie.getAdversaire(joueur);
        if (!(adversaire instanceof JoueurVirtuel) && borne.aTroupeNonChoisie(adversaire)) {
            vue.afficher(joueur.getNom() + " revendique la borne " + borne.getNumero() + ". "
                    + adversaire.getNom() + ", choisissez vos troupes d'élite :");
            configurerTroupes(borne.getCartes(adversaire));
        }
        return partie.revendiquerBorne(borne);
    }

    private void configurerTroupes(List<Carte> cartes) {
        for (Carte carte : cartes) {
            if (carte instanceof TroupeElite && !((TroupeElite) carte).estConfiguree()) {
                demanderConfiguration((TroupeElite) carte);
            }
        }
    }

    /**
     * Bornes que le joueur peut revendiquer, plus celles où l'adversaire humain
     * doit encore choisir ses troupes d'élite : la revendication dépend alors
     * de son choix.
     */
    private List<Borne> getBornesProposees(Partie partie, Joueur joueur) {
        List<Borne> revendicables = partie.getBornesRevendicables(joueur);
        Joueur adversaire = partie.getAdversaire(joueur);
        List<Borne> bornes = new ArrayList<>();
        for (Borne b : partie.getPlateau().getBornes()) {
            if (revendicables.contains(b) || (!(adversaire instanceof JoueurVirtuel)
                    && !b.estRevendiquee() && b.estComplete(joueur)
                    && b.aTroupeNonChoisie(adversaire))) {
                bornes.add(b);
            }
        }
        return bornes;
    }

    /**
     * Demande et joue l'action d'un joueur humain.
     *
     * @param partie la partie en cours
     * @param joueur le joueur humain dont c'est le tour
     * @return l'action jouée, ou {@code null} si le joueur quitte la partie
     */
    private ActionJeu demanderAction(Partie partie, Joueur joueur) {
        while (true) {
            vue.afficherMain(partie, joueur);
            String saisie = lireLigne(" Numéro de la carte à jouer, P = passer, "
                    + "D = défausse, S = pause/sauvegarde : ").trim().toUpperCase(Locale.ROOT);

            ActionJeu action;
            if (saisie.equals("D")) {
                vue.afficherDefausse(partie);
                continue;
            } else if (saisie.equals("S")) {
                if (!menuPause(partie)) {
                    return null;
                }
                continue;
            } else if (saisie.equals("P")) {
                action = ActionJeu.passer();
            } else {
                int indice = analyserEntier(saisie);
                if (indice < 1 || indice > joueur.getMain().size()) {
                    vue.afficherErreur("Numéro de carte invalide.");
                    continue;
                }
                action = construireAction(partie, joueur, joueur.getMain().get(indice - 1));
                if (action == null) {
                    continue;
                }
            }

            try {
                partie.jouerAction(action);
                demanderRemises(partie, joueur);
                return action;
            } catch (CoupInvalideException e) {
                vue.afficherErreur(e.getMessage());
            }
        }
    }

    private ActionJeu construireAction(Partie partie, Joueur joueur, Carte carte) {
        if (carte instanceof CarteClan) {
            Borne borne = choisirBorne("Borne où poser la carte",
                    partie.getBornesCibles(joueur, carte));
            return borne == null ? null : ActionJeu.jouer(TypeAction.POSER_CARTE, carte, borne);
        }

        CarteTactique tactique = (CarteTactique) carte;
        if (!partie.peutJouerTactique(joueur)) {
            vue.afficherErreur("Vous ne pouvez pas jouer de carte Tactique : "
                    + "vous en avez déjà joué une de plus que votre adversaire.");
            return null;
        }
        if (TroupeElite.estJoker(tactique) && joueur.aDejaJoueJoker()) {
            vue.afficherErreur("Vous avez déjà posé un Joker cette manche : "
                    + "le second reste dans votre main.");
            return null;
        }
        if (!tactique.peutEtreJouee(partie, joueur)) {
            vue.afficherErreur("Cette carte ne peut pas être jouée actuellement.");
            return null;
        }
        if (tactique instanceof CarteRuse) {
            return construireRuse(partie, joueur, (CarteRuse) tactique);
        }
        Borne borne = choisirBorne("Borne ciblée par " + tactique.getNom(),
                partie.getBornesCibles(joueur, tactique));
        return borne == null ? null
                : ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, tactique, borne);
    }

    private ActionJeu construireRuse(Partie partie, Joueur joueur, CarteRuse ruse) {
        switch (ruse.getType()) {
            case CHASSEUR_DE_TETE:
                return construireChasseur(partie, ruse);
            case RAVITAILLEMENT:
                return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, null);
            case STRATEGE:
                return construireStratege(partie, joueur, ruse);
            case BANSHEE:
                return construireBanshee(partie, joueur, ruse);
            case TRAITRE:
                return construireTraitre(partie, joueur, ruse);
            default:
                return null;
        }
    }

    private ActionJeu construireChasseur(Partie partie, CarteRuse ruse) {
        int restantClan = partie.getPiocheClan().getNombreCartes();
        int restantTactique = partie.getPiocheTactique().getNombreCartes();
        List<TypePioche> sources = new ArrayList<>();
        for (int i = 1; i <= Partie.NB_PIOCHES_CHASSEUR; i++) {
            TypePioche choix;
            if (restantClan == 0 || restantTactique == 0) {
                choix = (restantClan > 0 || restantTactique == 0)
                        ? TypePioche.CLAN : TypePioche.TACTIQUE;
            } else {
                String saisie = lireLigne(" Carte " + i + "/" + Partie.NB_PIOCHES_CHASSEUR
                        + " : C = pioche Clan (" + restantClan + "), T = pioche Tactique ("
                        + restantTactique + "), A = annuler : ").trim().toUpperCase(Locale.ROOT);
                if (saisie.equals("A")) {
                    return null;
                } else if (saisie.equals("C")) {
                    choix = TypePioche.CLAN;
                } else if (saisie.equals("T")) {
                    choix = TypePioche.TACTIQUE;
                } else {
                    vue.afficherErreur("Choix invalide.");
                    i--;
                    continue;
                }
            }
            if (choix == TypePioche.CLAN) {
                restantClan = Math.max(0, restantClan - 1);
            } else {
                restantTactique = Math.max(0, restantTactique - 1);
            }
            sources.add(choix);
        }
        return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, null).avecSourcesPioche(sources);
    }

    private ActionJeu construireStratege(Partie partie, Joueur joueur, CarteRuse ruse) {
        Borne source = choisirBorne("Borne contenant la carte à déplacer",
                ruse.getBornesCibles(partie, joueur));
        if (source == null) {
            return null;
        }
        Carte carte = choisirCarte("Carte à déplacer", source.getCartes(joueur), true);
        if (carte == null) {
            return null;
        }
        List<Borne> destinations = new ArrayList<>(partie.getBornesAccessibles(joueur));
        destinations.remove(source);

        while (true) {
            String saisie = lireLigne(" Borne de destination " + numeros(destinations)
                    + ", D = défausser la carte, A = annuler : ").trim().toUpperCase(Locale.ROOT);
            if (saisie.equals("A")) {
                return null;
            }
            ActionJeu action = ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, source);
            if (saisie.equals("D")) {
                return action.avecCible(carte, null);
            }
            Borne destination = trouverBorne(saisie, destinations);
            if (destination != null) {
                return action.avecCible(carte, destination);
            }
            vue.afficherErreur("Choix invalide.");
        }
    }

    private ActionJeu construireBanshee(Partie partie, Joueur joueur, CarteRuse ruse) {
        Borne source = choisirBorne("Borne visée par la Banshee",
                ruse.getBornesCibles(partie, joueur));
        if (source == null) {
            return null;
        }
        Carte carte = choisirCarte("Carte adverse à défausser",
                source.getCartes(partie.getAdversaire(joueur)), true);
        if (carte == null) {
            return null;
        }
        return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, source).avecCible(carte, null);
    }

    private ActionJeu construireTraitre(Partie partie, Joueur joueur, CarteRuse ruse) {
        Borne source = choisirBorne("Borne où voler une carte Clan",
                ruse.getBornesCibles(partie, joueur));
        if (source == null) {
            return null;
        }
        List<Carte> volables = new ArrayList<>();
        for (Carte c : source.getCartes(partie.getAdversaire(joueur))) {
            if (c instanceof CarteClan) {
                volables.add(c);
            }
        }
        Carte carte = choisirCarte("Carte Clan à voler", volables, true);
        if (carte == null) {
            return null;
        }
        Borne destination = choisirBorne("Borne où poser la carte volée",
                partie.getBornesAccessibles(joueur));
        if (destination == null) {
            return null;
        }
        return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, source)
                .avecCible(carte, destination);
    }

    private void demanderRemises(Partie partie, Joueur joueur) throws CoupInvalideException {
        while (partie.getNbRemisesEnAttente() > 0) {
            vue.afficherMain(partie, joueur);
            vue.afficher(" Chasseur de tête : remettez " + partie.getNbRemisesEnAttente()
                    + " carte(s) sous leur pioche.");
            Carte carte = choisirCarte("Carte à remettre", joueur.getMain(), false);
            partie.remettreSousPioche(carte);
        }
    }

    private void demanderRevendications(Partie partie, Joueur joueur)
            throws CoupInvalideException {
        while (!partie.isMancheTerminee()) {
            List<Borne> possibles = getBornesProposees(partie, joueur);
            if (possibles.isEmpty()) {
                return;
            }
            String saisie = lireLigne(" Vous pouvez revendiquer les bornes " + numeros(possibles)
                    + ". Numéro à revendiquer (Entrée = aucune) : ").trim();
            if (saisie.isEmpty()) {
                return;
            }
            Borne borne = trouverBorne(saisie, possibles);
            if (borne == null) {
                vue.afficherErreur("Cette borne n'est pas revendicable.");
            } else if (revendiquerAvecChoix(partie, joueur, borne)) {
                vue.afficher(joueur.getNom() + " revendique la borne " + borne.getNumero() + " !");
            } else {
                vue.afficherErreur("Revendication refusée : la combinaison de "
                        + joueur.getNom() + " ne bat pas celle de "
                        + partie.getAdversaire(joueur).getNom()
                        + ". Les troupes choisies le restent.");
            }
        }
    }

    private void demanderPioche(Partie partie) throws CoupInvalideException {
        List<TypePioche> possibles = partie.getTypesPiochePossibles();
        if (possibles.isEmpty()) {
            vue.afficher(" Vous ne piochez pas de carte.");
            return;
        }
        TypePioche choix = possibles.get(0);
        if (possibles.size() > 1) {
            int numero = lireEntier(" Piocher dans : 1 = pioche Clan ("
                    + partie.getPiocheClan().getNombreCartes() + "), 2 = pioche Tactique ("
                    + partie.getPiocheTactique().getNombreCartes() + ") : ", 1, 2);
            choix = (numero == 1) ? TypePioche.CLAN : TypePioche.TACTIQUE;
        }
        Carte carte = partie.piocher(choix);
        vue.afficher(" Vous piochez : " + carte);
    }

    private void demanderConfiguration(TroupeElite troupe) {
        vue.afficher("Configuration de : " + troupe.getNom() + " (choix définitif)");
        Couleur[] couleurs = Couleur.values();

        for (int i = 0; i < couleurs.length; i++) {
            vue.afficher((i + 1) + ". " + couleurs[i]);
        }
        int choix = lireEntier("Choisissez une couleur : ",
                1, couleurs.length);
        troupe.choisirCouleur(couleurs[choix - 1]);
        int[] valeurs = troupe.getValeursPossibles();
        if (valeurs.length == 1) {
            troupe.choisirValeur(valeurs[0]);
        } else {
            int valeur = lireEntier("Choisissez une valeur : ",
                    valeurs[0], valeurs[valeurs.length - 1]);
            troupe.choisirValeur(valeur);
        }
    }

    private Borne choisirBorne(String invite, List<Borne> options) {
        if (options.isEmpty()) {
            vue.afficherErreur("Aucune borne possible.");
            return null;
        }
        while (true) {
            String saisie = lireLigne(" " + invite + " " + numeros(options)
                    + " (A = annuler) : ").trim().toUpperCase(Locale.ROOT);
            if (saisie.equals("A")) {
                return null;
            }
            Borne borne = trouverBorne(saisie, options);
            if (borne != null) {
                return borne;
            }
            vue.afficherErreur("Borne invalide.");
        }
    }

    private Carte choisirCarte(String invite, List<Carte> options, boolean annulable) {
        if (options.isEmpty()) {
            vue.afficherErreur("Aucune carte possible.");
            return null;
        }
        int numero = 1;
        for (Carte c : options) {
            vue.afficher("   " + numero++ + ") " + c);
        }
        while (true) {
            String saisie = lireLigne(" " + invite + " (1-" + options.size()
                    + (annulable ? ", A = annuler" : "") + ") : ").trim().toUpperCase(Locale.ROOT);
            if (annulable && saisie.equals("A")) {
                return null;
            }
            int indice = analyserEntier(saisie);
            if (indice >= 1 && indice <= options.size()) {
                return options.get(indice - 1);
            }
            vue.afficherErreur("Numéro de carte invalide.");
        }
    }

    private Borne trouverBorne(String saisie, List<Borne> options) {
        int numero = analyserEntier(saisie);
        for (Borne b : options) {
            if (b.getNumero() == numero) {
                return b;
            }
        }
        return null;
    }

    private String numeros(List<Borne> bornes) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < bornes.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(bornes.get(i).getNumero());
        }
        return sb.append("]").toString();
    }

    private static int analyserEntier(String texte) {
        try {
            return Integer.parseInt(texte.trim());
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }

    private String lireLigne(String invite) {
        System.out.print(invite);
        System.out.flush();
        if (!entree.hasNextLine()) {
            throw new FinSaisieException();
        }
        return entree.nextLine();
    }

    private int lireEntier(String invite, int min, int max) {
        while (true) {
            int valeur = analyserEntier(lireLigne(invite));
            if (valeur >= min && valeur <= max) {
                return valeur;
            }
            vue.afficherErreur("Veuillez saisir un nombre entre " + min + " et " + max + ".");
        }
    }

    private boolean lireOuiNon(String question) {
        while (true) {
            String saisie = lireLigne(question + " (o/n) : ").trim().toLowerCase(Locale.ROOT);
            if (saisie.equals("o") || saisie.equals("oui")) {
                return true;
            }
            if (saisie.equals("n") || saisie.equals("non")) {
                return false;
            }
            vue.afficherErreur("Répondez par o ou n.");
        }
    }
}
