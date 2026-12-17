package package_jeu;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import package_carte.Carte;
import package_carte.CarteClan;
import package_carte.CarteTactique;
import package_carte.FabriqueCarte;
import package_carte.Pioche;
import package_carte.TypePioche;
import package_joueur.ActionJeu;
import package_joueur.Joueur;
import package_plateau.Borne;
import package_plateau.Plateau;

/**
 * Moteur d'une partie de Schotten Totten : deux joueurs, un plateau de neuf
 * bornes, une ou deux pioches et une défausse. Une partie se compose d'une ou
 * plusieurs manches.
 *
 * <p>Cette classe applique toutes les règles du jeu mais ne réalise aucune
 * entrée/sortie : elle peut donc être pilotée indifféremment par une
 * interface console ou graphique. Un tour de jeu se déroule dans cet ordre :</p>
 * <ol>
 * <li>{@link #jouerAction(ActionJeu)} : poser une carte, jouer une carte
 *     Tactique ou passer ;</li>
 * <li>{@link #revendiquerBorne(Borne)} : revendiquer zéro, une ou plusieurs
 *     bornes ;</li>
 * <li>{@link #piocher(TypePioche)} : compléter sa main ;</li>
 * <li>{@link #changerJoueur()} : donner la main à l'adversaire.</li>
 * </ol>
 * <p>Toute action interdite par les règles lève une
 * {@link CoupInvalideException} sans modifier la partie.</p>
 */
public class Partie implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Points de victoire gagnés par le vainqueur d'une manche. */
    public static final int POINTS_VICTOIRE = 5;

    /** Nombre de pioches choisies par le Chasseur de tête. */
    public static final int NB_PIOCHES_CHASSEUR = 3;

    private static final int BORNES_POUR_VICTOIRE = 5;
    private static final int BORNES_ADJACENTES_POUR_VICTOIRE = 3;
    private static final int TAILLE_MAIN_BASE = 6;
    private static final int TAILLE_MAIN_TACTIQUE = 7;
    private static final int PASSES_POUR_BLOCAGE = 2;
    private static final int CARTES_A_REMETTRE = 2;
    private static final int CARTES_RAVITAILLEMENT = 2;

    private Joueur joueurCourant;
    private EtatPartie etat;
    private final ModePartie mode;
    private final boolean extensions;
    private final int nbManches;
    private final Joueur joueur1;
    private final Joueur joueur2;
    private Plateau plateau;
    private Pioche piocheClan;
    private Pioche piocheTactique;
    private List<Carte> defausse;

    private int mancheCourante;
    private int scoreJ1;
    private int scoreJ2;
    private Joueur premierJoueur;
    private Joueur gagnantManche;
    private boolean mancheTerminee;

    private boolean carteJouee;
    private boolean tourPasse;
    private boolean aPioche;
    private int passesConsecutifs;
    private int remisesEnAttente;

    /**
     * Crée une partie d'une seule manche, sans extensions.
     *
     * @param joueur1 le premier joueur
     * @param joueur2 le second joueur
     * @param mode le mode de jeu
     * @throws IllegalArgumentException si les joueurs sont nuls ou identiques
     */
    public Partie(Joueur joueur1, Joueur joueur2, ModePartie mode) {
        this(joueur1, joueur2, mode, false, 1);
    }

    /**
     * Crée une partie. Elle doit ensuite être démarrée avec
     * {@link #initialiser()}.
     *
     * @param joueur1 le premier joueur
     * @param joueur2 le second joueur
     * @param mode le mode de jeu
     * @param extensions {@code true} pour ajouter les cartes d'extension
     *        (variante tactique uniquement)
     * @param nbManches le nombre de manches à jouer (au moins 1)
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public Partie(Joueur joueur1, Joueur joueur2, ModePartie mode,
            boolean extensions, int nbManches) {
        if (joueur1 == null || joueur2 == null || joueur1 == joueur2) {
            throw new IllegalArgumentException("Il faut deux joueurs distincts");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Mode de partie invalide");
        }
        if (nbManches < 1) {
            throw new IllegalArgumentException("Il faut au moins une manche");
        }
        if (extensions && mode != ModePartie.TACTIQUE) {
            throw new IllegalArgumentException(
                    "Les extensions nécessitent la variante tactique");
        }
        this.joueur1 = joueur1;
        this.joueur2 = joueur2;
        this.mode = mode;
        this.extensions = extensions;
        this.nbManches = nbManches;
        this.etat = EtatPartie.EN_PAUSE;
        this.defausse = new ArrayList<>();
    }

    /**
     * Démarre la partie : première manche, premier joueur tiré au sort.
     */
    public void initialiser() {
        mancheCourante = 1;
        scoreJ1 = 0;
        scoreJ2 = 0;
        Joueur premier = new Random().nextBoolean() ? joueur1 : joueur2;
        demarrerManche(premier);
    }

    private void demarrerManche(Joueur premier) {
        plateau = new Plateau();
        plateau.initialiserJoueurs(joueur1, joueur2);
        piocheClan = FabriqueCarte.creerPiocheClan();
        piocheTactique = (mode == ModePartie.TACTIQUE)
                ? FabriqueCarte.creerPiocheTactique(extensions) : null;
        defausse = new ArrayList<>();

        joueur1.reinitialiser();
        joueur2.reinitialiser();
        for (int i = 0; i < getTailleMain(); i++) {
            joueur1.recevoirCarte(piocheClan.tirer());
            joueur2.recevoirCarte(piocheClan.tirer());
        }

        premierJoueur = premier;
        joueurCourant = premier;
        gagnantManche = null;
        mancheTerminee = false;
        carteJouee = false;
        tourPasse = false;
        aPioche = false;
        passesConsecutifs = 0;
        remisesEnAttente = 0;
        etat = EtatPartie.EN_COURS;
    }

    /**
     * Démarre la manche suivante. Les scores sont conservés et le joueur qui
     * ne commençait pas la manche précédente commence celle-ci.
     *
     * @throws CoupInvalideException si la manche en cours n'est pas terminée
     *         ou s'il n'y a plus de manche à jouer
     */
    public void nouvelleManche() throws CoupInvalideException {
        if (!mancheTerminee) {
            throw new CoupInvalideException("La manche en cours n'est pas terminée.");
        }
        if (etat == EtatPartie.TERMINEE) {
            throw new CoupInvalideException("Toutes les manches ont été jouées.");
        }
        mancheCourante++;
        demarrerManche(getAdversaire(premierJoueur));
    }

    /**
     * Suspend la partie. Aucune action n'est possible tant qu'elle n'est pas
     * reprise.
     */
    public void mettreEnPause() {
        if (etat == EtatPartie.EN_COURS) {
            etat = EtatPartie.EN_PAUSE;
        }
    }

    /**
     * Reprend une partie suspendue.
     */
    public void reprendre() {
        if (etat == EtatPartie.EN_PAUSE && plateau != null) {
            etat = EtatPartie.EN_COURS;
        }
    }

    /**
     * Retourne l'adversaire d'un joueur.
     *
     * @param j un des deux joueurs de la partie
     * @return l'autre joueur
     * @throws IllegalArgumentException si le joueur ne participe pas à la partie
     */
    public Joueur getAdversaire(Joueur j) {
        if (j == joueur1) {
            return joueur2;
        }
        if (j == joueur2) {
            return joueur1;
        }
        throw new IllegalArgumentException("Joueur inconnu");
    }

    /**
     * Retourne le nombre de cartes d'une main complète : 6 en mode de base,
     * 7 en variante tactique.
     *
     * @return la taille d'une main complète
     */
    public int getTailleMain() {
        return mode == ModePartie.TACTIQUE ? TAILLE_MAIN_TACTIQUE : TAILLE_MAIN_BASE;
    }

    /**
     * Retourne le premier joueur de la partie.
     *
     * @return le joueur 1
     */
    public Joueur getJoueur1() {
        return joueur1;
    }

    /**
     * Retourne le second joueur de la partie.
     *
     * @return le joueur 2
     */
    public Joueur getJoueur2() {
        return joueur2;
    }

    /**
     * Retourne le joueur dont c'est le tour.
     *
     * @return le joueur courant
     */
    public Joueur getJoueurCourant() {
        return joueurCourant;
    }

    /**
     * Retourne l'état de la partie.
     *
     * @return l'état de la partie
     */
    public EtatPartie getEtat() {
        return etat;
    }

    /**
     * Retourne le mode de jeu.
     *
     * @return le mode de jeu
     */
    public ModePartie getMode() {
        return mode;
    }

    /**
     * Indique si les cartes d'extension sont utilisées.
     *
     * @return {@code true} si les extensions sont activées
     */
    public boolean isExtensions() {
        return extensions;
    }

    /**
     * Retourne le plateau de la manche en cours.
     *
     * @return le plateau
     */
    public Plateau getPlateau() {
        return plateau;
    }

    /**
     * Retourne la pioche des cartes Clan.
     *
     * @return la pioche Clan
     */
    public Pioche getPiocheClan() {
        return piocheClan;
    }

    /**
     * Retourne la pioche des cartes Tactique.
     *
     * @return la pioche Tactique, ou {@code null} en mode de base
     */
    public Pioche getPiocheTactique() {
        return piocheTactique;
    }

    /**
     * Retourne la défausse, que tout joueur peut consulter à tout moment.
     *
     * @return une vue non modifiable de la défausse
     */
    public List<Carte> getDefausse() {
        return Collections.unmodifiableList(defausse);
    }

    /**
     * Retourne le numéro de la manche en cours.
     *
     * @return le numéro de la manche, à partir de 1
     */
    public int getMancheCourante() {
        return mancheCourante;
    }

    /**
     * Retourne le nombre total de manches à jouer.
     *
     * @return le nombre de manches
     */
    public int getNbManches() {
        return nbManches;
    }

    /**
     * Retourne les points de victoire d'un joueur.
     *
     * @param j un des deux joueurs
     * @return son score
     */
    public int getScore(Joueur j) {
        if (j == joueur1) {
            return scoreJ1;
        }
        if (j == joueur2) {
            return scoreJ2;
        }
        throw new IllegalArgumentException("Joueur inconnu");
    }

    /**
     * Indique si la manche en cours est terminée.
     *
     * @return {@code true} si la manche est terminée
     */
    public boolean isMancheTerminee() {
        return mancheTerminee;
    }

    /**
     * Retourne le vainqueur de la manche.
     *
     * @return le vainqueur, ou {@code null} si la manche n'est pas terminée
     *         ou s'il y a égalité
     */
    public Joueur getGagnantManche() {
        return gagnantManche;
    }

    /**
     * Retourne le vainqueur de la partie complète.
     *
     * @return le joueur qui a le plus de points une fois toutes les manches
     *         jouées, ou {@code null} si la partie n'est pas terminée ou en
     *         cas d'égalité
     */
    public Joueur getGagnantPartie() {
        if (etat != EtatPartie.TERMINEE) {
            return null;
        }
        if (scoreJ1 > scoreJ2) {
            return joueur1;
        }
        if (scoreJ2 > scoreJ1) {
            return joueur2;
        }
        return null;
    }

    /**
     * Retourne le nombre de cartes que le joueur courant doit encore remettre
     * sous les pioches (Chasseur de tête).
     *
     * @return le nombre de cartes à remettre
     */
    public int getNbRemisesEnAttente() {
        return remisesEnAttente;
    }

    /**
     * Indique si un joueur a le droit de jouer une carte Tactique de plus :
     * il ne peut pas en avoir joué plus d'une de plus que son adversaire.
     *
     * @param j le joueur
     * @return {@code true} si une carte Tactique peut être jouée
     */
    public boolean peutJouerTactique(Joueur j) {
        return mode == ModePartie.TACTIQUE
                && j.getNbTactiquesJouees() <= getAdversaire(j).getNbTactiquesJouees();
    }

    /**
     * Retourne les bornes qui peuvent recevoir un joueur, c'est-à-dire non
     * revendiquées et dont son côté n'est pas complet.
     *
     * @param j le joueur
     * @return les bornes accessibles
     */
    public List<Borne> getBornesAccessibles(Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        for (Borne b : plateau.getBornes()) {
            if (b.peutRecevoir(j)) {
                bornes.add(b);
            }
        }
        return bornes;
    }

    /**
     * Retourne les bornes sur lesquelles un joueur peut jouer une carte de sa
     * main. Pour une carte Tactique, la liste est vide si la limite de cartes
     * Tactique est atteinte ou si la carte ne se joue pas sur une borne.
     *
     * @param j le joueur
     * @param c la carte à jouer
     * @return les bornes cibles possibles
     */
    public List<Borne> getBornesCibles(Joueur j, Carte c) {
        if (c instanceof CarteTactique) {
            if (!peutJouer(j, c)) {
                return new ArrayList<>();
            }
            return ((CarteTactique) c).getBornesCibles(this, j);
        }
        if (c instanceof CarteClan) {
            return getBornesAccessibles(j);
        }
        return new ArrayList<>();
    }

    /**
     * Indique si un joueur peut jouer une carte dans l'état actuel du jeu.
     *
     * @param j le joueur
     * @param c la carte
     * @return {@code true} si la carte est jouable
     */
    public boolean peutJouer(Joueur j, Carte c) {
        if (c instanceof CarteTactique) {
            return peutJouerTactique(j) && ((CarteTactique) c).peutEtreJouee(this, j);
        }
        if (c instanceof CarteClan) {
            return !getBornesAccessibles(j).isEmpty();
        }
        return false;
    }

    /**
     * Indique si un joueur a le droit de passer son tour : c'est le cas
     * lorsqu'il ne peut poser aucune carte Clan (main sans carte Clan ou
     * toutes les bornes disponibles de son côté complètes).
     *
     * @param j le joueur
     * @return {@code true} si le joueur peut passer
     */
    public boolean peutPasser(Joueur j) {
        for (Carte c : j.getMain()) {
            if (c instanceof CarteClan && peutJouer(j, c)) {
                return false;
            }
        }
        return true;
    }

    private void verifierEnCours() throws CoupInvalideException {
        if (etat == EtatPartie.EN_PAUSE) {
            throw new CoupInvalideException("La partie n'est pas en cours (pause).");
        }
        if (etat == EtatPartie.TERMINEE || mancheTerminee) {
            throw new CoupInvalideException("La manche est terminée.");
        }
    }

    private void verifierPeutJouer() throws CoupInvalideException {
        verifierEnCours();
        if (remisesEnAttente > 0) {
            throw new CoupInvalideException("Vous devez d'abord remettre "
                    + remisesEnAttente + " carte(s) sous les pioches.");
        }
        if (carteJouee || tourPasse) {
            throw new CoupInvalideException("Vous avez déjà joué ou passé ce tour-ci.");
        }
    }

    private void verifierDansMain(Joueur j, Carte c) throws CoupInvalideException {
        if (c == null || !j.getMain().contains(c)) {
            throw new CoupInvalideException("Cette carte n'est pas dans votre main.");
        }
    }

    /**
     * Joue l'action choisie par le joueur courant.
     *
     * @param action l'action à réaliser
     * @throws CoupInvalideException si l'action est interdite
     */
    public void jouerAction(ActionJeu action) throws CoupInvalideException {
        if (action == null) {
            throw new IllegalArgumentException("Action invalide");
        }
        switch (action.getType()) {
            case PASSER:
                passer();
                break;
            case POSER_CARTE:
                jouerCarte(action.getCarte(), action.getBorne());
                break;
            case JOUER_TACTIQUE:
                jouerTactique(action);
                break;
            default:
                throw new CoupInvalideException("Action inconnue.");
        }
    }

    /**
     * Pose une carte Clan du joueur courant devant une borne.
     *
     * @param carte la carte Clan à poser
     * @param borne la borne choisie
     * @throws CoupInvalideException si la pose est interdite
     */
    public void jouerCarte(Carte carte, Borne borne) throws CoupInvalideException {
        verifierPeutJouer();
        Joueur j = joueurCourant;
        if (!(carte instanceof CarteClan)) {
            throw new CoupInvalideException("Seule une carte Clan se pose ainsi.");
        }
        verifierDansMain(j, carte);
        if (borne == null || !getBornesCibles(j, carte).contains(borne)) {
            throw new CoupInvalideException("Cette borne ne peut pas recevoir la carte.");
        }
        borne.poser(carte, j);
        j.retirerCarte(carte);
        carteJouee = true;
        passesConsecutifs = 0;
    }

    private void jouerTactique(ActionJeu action) throws CoupInvalideException {
        verifierPeutJouer();
        Joueur j = joueurCourant;
        Carte carte = action.getCarte();
        if (!(carte instanceof CarteTactique)) {
            throw new CoupInvalideException("Cette carte n'est pas une carte Tactique.");
        }
        verifierDansMain(j, carte);
        if (mode != ModePartie.TACTIQUE) {
            throw new CoupInvalideException("Les cartes Tactique ne sont pas utilisées.");
        }
        if (!peutJouerTactique(j)) {
            throw new CoupInvalideException("Vous avez déjà joué une carte Tactique "
                    + "de plus que votre adversaire.");
        }
        CarteTactique tactique = (CarteTactique) carte;
        if (!tactique.peutEtreJouee(this, j)) {
            throw new CoupInvalideException("Cette carte ne peut pas être jouée maintenant.");
        }
        tactique.appliquerEffet(this, j, action);
        j.retirerCarte(carte);
        j.incrementerTactiquesJouees();
        carteJouee = true;
        passesConsecutifs = 0;
    }

    /**
     * Le joueur courant passe son tour sans jouer de carte.
     *
     * @throws CoupInvalideException si une carte Clan est jouable
     */
    public void passer() throws CoupInvalideException {
        verifierPeutJouer();
        if (!peutPasser(joueurCourant)) {
            throw new CoupInvalideException(
                    "Vous devez jouer une carte : une carte Clan est jouable.");
        }
        passesConsecutifs++;
        tourPasse = true;
    }

    /**
     * Retourne les cartes que l'adversaire du joueur courant pourrait encore
     * poser, du point de vue de ce dernier : les pioches et les deux mains
     * (ses propres cartes en main ne comptent pas dans une preuve de
     * revendication).
     */
    private List<Carte> getCartesInconnues() {
        List<Carte> cartes = new ArrayList<>(piocheClan.getCartes());
        if (piocheTactique != null) {
            cartes.addAll(piocheTactique.getCartes());
        }
        cartes.addAll(joueur1.getMain());
        cartes.addAll(joueur2.getMain());
        return cartes;
    }

    /**
     * Retourne les bornes qu'un joueur peut revendiquer dans l'état actuel du
     * jeu : combinaison complète meilleure que celle de l'adversaire, ou
     * revendication anticipée prouvée.
     *
     * @param j le joueur qui revendique
     * @return les bornes revendicables
     */
    public List<Borne> getBornesRevendicables(Joueur j) {
        List<Borne> bornes = new ArrayList<>();
        if (tourPasse) {
            return bornes;
        }
        List<Carte> inconnues = getCartesInconnues();
        for (Borne b : plateau.getBornes()) {
            if (b.peutRevendiquer(j, inconnues)) {
                bornes.add(b);
            }
        }
        return bornes;
    }

    /**
     * Le joueur courant tente de revendiquer une borne. Cette action n'est
     * possible qu'après avoir joué une carte (ou passé) et avant de piocher.
     *
     * @param borne la borne à revendiquer
     * @return {@code true} si la borne a été revendiquée, {@code false} si
     *         les conditions de revendication ne sont pas remplies
     * @throws CoupInvalideException si la revendication n'est pas autorisée à
     *         ce moment du tour
     */
    public boolean revendiquerBorne(Borne borne) throws CoupInvalideException {
        verifierEnCours();
        if (remisesEnAttente > 0 || !carteJouee) {
            throw new CoupInvalideException(
                    "Vous devez d'abord jouer une carte pour revendiquer.");
        }
        if (aPioche) {
            throw new CoupInvalideException("Vous avez déjà pioché : trop tard pour revendiquer.");
        }
        if (borne == null || plateau.getBorne(borne.getNumero()) != borne) {
            throw new CoupInvalideException("Borne inconnue.");
        }
        boolean revendiquee = borne.revendiquer(joueurCourant, getCartesInconnues());
        if (revendiquee) {
            passesConsecutifs = 0;
            verifierVictoire();
        }
        return revendiquee;
    }

    /**
     * Vérifie si la manche est gagnée : un joueur contrôle cinq bornes ou
     * trois bornes adjacentes. La manche s'arrête alors immédiatement et les
     * points sont attribués. Par sécurité, une manche bloquée (les deux
     * joueurs passent à la suite sans rien revendiquer) est aussi terminée.
     *
     * @return le vainqueur de la manche, ou {@code null} si elle continue
     *         (ou en cas d'égalité sur une manche bloquée)
     */
    public Joueur verifierVictoire() {
        if (mancheTerminee) {
            return gagnantManche;
        }
        if (aGagne(joueur1)) {
            terminerManche(joueur1);
        } else if (aGagne(joueur2)) {
            terminerManche(joueur2);
        } else if (passesConsecutifs >= PASSES_POUR_BLOCAGE) {
            terminerManche(departager());
        }
        return gagnantManche;
    }

    private boolean aGagne(Joueur j) {
        return plateau.compterBornes(j) >= BORNES_POUR_VICTOIRE
                || plateau.aBornesAdjacentes(j, BORNES_ADJACENTES_POUR_VICTOIRE);
    }

    private Joueur departager() {
        int bornes1 = plateau.compterBornes(joueur1);
        int bornes2 = plateau.compterBornes(joueur2);
        if (bornes1 > bornes2) {
            return joueur1;
        }
        if (bornes2 > bornes1) {
            return joueur2;
        }
        return null;
    }

    private void terminerManche(Joueur vainqueur) {
        mancheTerminee = true;
        gagnantManche = vainqueur;
        int bornes1 = plateau.compterBornes(joueur1);
        int bornes2 = plateau.compterBornes(joueur2);
        if (vainqueur == joueur1) {
            scoreJ1 += POINTS_VICTOIRE;
            scoreJ2 += bornes2;
        } else if (vainqueur == joueur2) {
            scoreJ2 += POINTS_VICTOIRE;
            scoreJ1 += bornes1;
        } else {
            scoreJ1 += bornes1;
            scoreJ2 += bornes2;
        }
        if (mancheCourante >= nbManches) {
            etat = EtatPartie.TERMINEE;
        }
    }

    /**
     * Retourne les pioches dans lesquelles le joueur courant peut piocher :
     * aucune si sa main est déjà complète, sinon les pioches non vides.
     *
     * @return les types de pioche possibles (liste vide s'il n'y a rien à piocher)
     */
    public List<TypePioche> getTypesPiochePossibles() {
        List<TypePioche> types = new ArrayList<>();
        if (tourPasse || joueurCourant.getMain().size() >= getTailleMain()) {
            return types;
        }
        if (!piocheClan.estVide()) {
            types.add(TypePioche.CLAN);
        }
        if (piocheTactique != null && !piocheTactique.estVide()) {
            types.add(TypePioche.TACTIQUE);
        }
        return types;
    }

    private Pioche getPioche(TypePioche type) {
        return type == TypePioche.CLAN ? piocheClan : piocheTactique;
    }

    /**
     * Le joueur courant pioche une carte pour compléter sa main.
     *
     * @param type la pioche choisie
     * @return la carte piochée
     * @throws CoupInvalideException si le joueur ne peut pas piocher
     */
    public Carte piocher(TypePioche type) throws CoupInvalideException {
        verifierEnCours();
        if (remisesEnAttente > 0 || !carteJouee) {
            throw new CoupInvalideException("Vous devez d'abord terminer votre action.");
        }
        if (aPioche) {
            throw new CoupInvalideException("Vous avez déjà pioché ce tour-ci.");
        }
        if (joueurCourant.getMain().size() >= getTailleMain()) {
            throw new CoupInvalideException("Votre main est déjà complète.");
        }
        Pioche pioche = (type == null) ? null : getPioche(type);
        if (pioche == null || pioche.estVide()) {
            throw new CoupInvalideException("Cette pioche est vide ou n'existe pas.");
        }
        Carte carte = pioche.tirer();
        joueurCourant.recevoirCarte(carte);
        aPioche = true;
        return carte;
    }

    /**
     * Termine le tour du joueur courant et donne la main à l'adversaire. Si
     * la manche se termine à ce moment (manche bloquée), le joueur ne change
     * pas.
     *
     * @throws CoupInvalideException si le tour n'est pas terminé (action non
     *         jouée, carte à remettre, pioche à effectuer)
     */
    public void changerJoueur() throws CoupInvalideException {
        verifierEnCours();
        if (remisesEnAttente > 0) {
            throw new CoupInvalideException("Vous devez d'abord remettre "
                    + remisesEnAttente + " carte(s) sous les pioches.");
        }
        if (!carteJouee && !tourPasse) {
            throw new CoupInvalideException("Vous devez d'abord jouer une carte ou passer.");
        }
        if (!aPioche && !getTypesPiochePossibles().isEmpty()) {
            throw new CoupInvalideException("Vous devez d'abord piocher.");
        }
        verifierVictoire();
        if (mancheTerminee) {
            return;
        }
        joueurCourant = getAdversaire(joueurCourant);
        carteJouee = false;
        tourPasse = false;
        aPioche = false;
    }

    /**
     * Place une carte dans la défausse.
     *
     * @param c la carte défaussée
     */
    public void defausser(Carte c) {
        if (c != null) {
            defausse.add(c);
        }
    }

    /**
     * Effet du Chasseur de tête : le joueur pioche trois cartes dans les
     * pioches choisies, puis doit remettre deux cartes de sa main sous les
     * pioches correspondantes (voir {@link #remettreSousPioche(Carte)}).
     *
     * @param j le joueur qui joue la carte
     * @param sources les trois pioches choisies, une par carte piochée
     * @throws CoupInvalideException si le choix des pioches est invalide
     */
    public void appliquerChasseurDeTete(Joueur j, List<TypePioche> sources)
            throws CoupInvalideException {
        if (sources == null || sources.size() != NB_PIOCHES_CHASSEUR) {
            throw new CoupInvalideException("Il faut choisir exactement "
                    + NB_PIOCHES_CHASSEUR + " pioches.");
        }
        int nbClan = 0;
        int nbTactique = 0;
        for (TypePioche type : sources) {
            if (type == null) {
                throw new CoupInvalideException("Pioche invalide.");
            }
            if (type == TypePioche.CLAN) {
                nbClan++;
            } else {
                nbTactique++;
            }
        }
        if (nbClan > piocheClan.getNombreCartes()
                || nbTactique > piocheTactique.getNombreCartes()) {
            throw new CoupInvalideException(
                    "Nombre de cartes insuffisant dans les pioches choisies.");
        }
        for (TypePioche type : sources) {
            Pioche pioche = getPioche(type);
            j.recevoirCarte(pioche.tirer());
        }

        remisesEnAttente = CARTES_A_REMETTRE;
    }

    /**
     * Remet une carte de la main du joueur courant sous la pioche qui lui
     * correspond (Clan ou Tactique), après un Chasseur de tête.
     *
     * @param carte la carte à remettre
     * @throws CoupInvalideException si aucune remise n'est attendue ou si la
     *         carte n'est pas dans la main du joueur
     */
    public void remettreSousPioche(Carte carte) throws CoupInvalideException {
        verifierEnCours();
        if (remisesEnAttente <= 0) {
            throw new CoupInvalideException("Aucune carte à remettre sous les pioches.");
        }
        verifierDansMain(joueurCourant, carte);
        Pioche cible = (carte instanceof CarteTactique) ? piocheTactique : piocheClan;
        cible.ajouterCarte(carte);
        joueurCourant.retirerCarte(carte);
        remisesEnAttente--;
    }

    /**
     * Effet du Ravitaillement (extension) : le joueur pioche immédiatement
     * deux cartes Clan.
     *
     * @param j le joueur qui joue la carte
     */
    public void appliquerRavitaillement(Joueur j) {
        for (int i = 0; i < CARTES_RAVITAILLEMENT && !piocheClan.estVide(); i++) {
            j.recevoirCarte(piocheClan.tirer());
        }
    }

    /**
     * Effet du Stratège : déplace une carte du joueur vers une autre borne non
     * revendiquée, ou la défausse.
     *
     * @param j le joueur qui joue la carte
     * @param source la borne qui contient la carte
     * @param carte la carte déplacée
     * @param destination la borne de destination, ou {@code null} pour défausser
     * @throws CoupInvalideException si le déplacement est invalide
     */
    public void appliquerStratege(Joueur j, Borne source, Carte carte, Borne destination)
            throws CoupInvalideException {
        if (source == null || carte == null || source.estRevendiquee()
                || !source.getCartes(j).contains(carte)) {
            throw new CoupInvalideException("Carte à déplacer invalide.");
        }
        if (destination != null) {
            if (destination == source) {
                throw new CoupInvalideException("La destination doit être une autre borne.");
            }
            if (!destination.peutRecevoir(j)) {
                throw new CoupInvalideException(
                        "La borne de destination ne peut pas recevoir la carte.");
            }
        }
        source.retirer(carte, j);
        if (destination == null) {
            defausser(carte);
        } else {
            destination.poser(carte, j);
        }
    }

    /**
     * Effet de la Banshee : défausse une carte posée par l'adversaire sur une
     * borne non revendiquée.
     *
     * @param j le joueur qui joue la carte
     * @param borne la borne visée
     * @param carte la carte adverse défaussée
     * @throws CoupInvalideException si la cible est invalide ou protégée
     */
    public void appliquerBanshee(Joueur j, Borne borne, Carte carte)
            throws CoupInvalideException {
        Joueur adversaire = getAdversaire(j);
        if (borne == null || carte == null || borne.estRevendiquee()
                || !borne.getCartes(adversaire).contains(carte)) {
            throw new CoupInvalideException("Carte adverse invalide.");
        }
        if (borne.estProtegee(adversaire)) {
            throw new CoupInvalideException("Les cartes adverses sont protégées par un Rempart.");
        }
        borne.retirer(carte, adversaire);
        defausser(carte);
    }

    /**
     * Effet du Traître : prend une carte Clan de l'adversaire sur une borne non
     * revendiquée et la pose du côté du joueur sur une borne non revendiquée.
     *
     * @param j le joueur qui joue la carte
     * @param borne la borne où se trouve la carte adverse
     * @param carte la carte Clan adverse volée
     * @param destination la borne où la carte est posée du côté du joueur
     * @throws CoupInvalideException si la cible ou la destination est invalide
     */
    public void appliquerTraitre(Joueur j, Borne borne, Carte carte, Borne destination)
            throws CoupInvalideException {
        Joueur adversaire = getAdversaire(j);
        if (borne == null || carte == null || borne.estRevendiquee()
                || !(carte instanceof CarteClan)
                || !borne.getCartes(adversaire).contains(carte)) {
            throw new CoupInvalideException("Carte Clan adverse invalide.");
        }
        if (borne.estProtegee(adversaire)) {
            throw new CoupInvalideException("Les cartes adverses sont protégées par un Rempart.");
        }
        if (destination == null || !destination.peutRecevoir(j)) {
            throw new CoupInvalideException(
                    "La borne de destination ne peut pas recevoir la carte.");
        }
        borne.retirer(carte, adversaire);
        destination.poser(carte, j);
    }
}
