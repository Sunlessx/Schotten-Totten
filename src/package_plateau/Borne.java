package package_plateau;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import package_carte.Carte;
import package_carte.CarteEvaluable;
import package_carte.CarteModeCombat;
import package_carte.TroupeElite;
import package_carte.TypeTroupeElite;
import package_combinaison.Combinaison;
import package_combinaison.EvaluateurCombinaison;
import package_joueur.Joueur;
import package_joueur.JoueurVirtuel;

/**
 * Tuile Borne : elle reçoit les cartes de chaque joueur, de son côté de la
 * frontière, et peut être revendiquée par l'un d'eux.
 */
public class Borne implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int NB_BORNES = 9;
    private static final int CAPACITE_NORMALE = 3;
    private static final int CAPACITE_COMBAT_DE_BOUE = 4;

    private final int numero;
    private final List<Carte> cartesJ1;
    private final List<Carte> cartesJ2;
    private Joueur proprietaire;
    private int capaciteParCote;
    private final List<CarteModeCombat> cartesModeCombat;

    private Joueur joueur1;
    private Joueur joueur2;
    private Joueur premierJoueurComplet;
    private Joueur coteProtege;

    /**
     * Crée une borne vide.
     *
     * @param numero numéro de la borne, entre 1 et 9
     * @throws IllegalArgumentException si le numéro est invalide
     */
    public Borne(int numero) {
        if (numero < 1 || numero > NB_BORNES) {
            throw new IllegalArgumentException("Numéro invalide");
        }
        this.numero = numero;
        cartesJ1 = new ArrayList<>();
        cartesJ2 = new ArrayList<>();
        cartesModeCombat = new ArrayList<>();
        proprietaire = null;
        premierJoueurComplet = null;
        coteProtege = null;
        capaciteParCote = CAPACITE_NORMALE;
    }

    /**
     * Associe les deux joueurs à la borne.
     *
     * @param j1 le premier joueur
     * @param j2 le second joueur
     * @throws IllegalArgumentException si les joueurs sont nuls ou identiques
     * @throws IllegalStateException si les joueurs sont déjà initialisés
     */
    public void initialiserJoueurs(Joueur j1, Joueur j2) {
        if (j1 == null || j2 == null || j1 == j2) {
            throw new IllegalArgumentException("Joueurs invalides");
        }
        if (joueur1 != null || joueur2 != null) {
            throw new IllegalStateException("Joueurs déjà initialisés");
        }
        joueur1 = j1;
        joueur2 = j2;
    }

    private List<Carte> getCartesInternes(Joueur j) {
        if (j != null && j == joueur1) {
            return cartesJ1;
        }
        if (j != null && j == joueur2) {
            return cartesJ2;
        }
        throw new IllegalArgumentException("Joueur inconnu");
    }

    /**
     * Retourne les cartes posées par un joueur, sans autoriser leur
     * modification.
     *
     * @param j le joueur
     * @return les cartes du joueur sur cette borne
     */
    public List<Carte> getCartes(Joueur j) {
        return Collections.unmodifiableList(getCartesInternes(j));
    }

    /**
     * Retourne l'adversaire d'un joueur.
     *
     * @param j le joueur
     * @return l'autre joueur
     */
    public Joueur getAdversaire(Joueur j) {
        if (j != null && j == joueur1) {
            return joueur2;
        }
        if (j != null && j == joueur2) {
            return joueur1;
        }
        throw new IllegalArgumentException("Joueur inconnu");
    }

    /**
     * Indique si un joueur peut encore poser une carte sur la borne.
     *
     * @param j le joueur
     * @return {@code true} si la borne n'est pas revendiquée et que le côté du
     *         joueur n'est pas complet
     */
    public boolean peutRecevoir(Joueur j) {
        if (proprietaire != null || j == null) {
            return false;
        }
        if (j != joueur1 && j != joueur2) {
            return false;
        }
        return getCartesInternes(j).size() < capaciteParCote;
    }

    /**
     * Indique si le côté d'un joueur contient le nombre de cartes requis.
     *
     * @param j le joueur
     * @return {@code true} si la combinaison du joueur est complète
     */
    public boolean estComplete(Joueur j) {
        return getCartesInternes(j).size() == capaciteParCote;
    }

    /**
     * Pose une carte du côté d'un joueur.
     *
     * @param c la carte à poser
     * @param j le joueur qui la pose
     * @throws IllegalArgumentException si la carte n'est pas évaluable ou déjà posée
     * @throws IllegalStateException si la pose est impossible
     */
    public void poser(Carte c, Joueur j) {
        if (!(c instanceof CarteEvaluable)) {
            throw new IllegalArgumentException("Carte non évaluable");
        }
        if (!peutRecevoir(j)) {
            throw new IllegalStateException("Pose impossible");
        }
        if (cartesJ1.contains(c) || cartesJ2.contains(c)) {
            throw new IllegalArgumentException("Carte déjà posée");
        }
        getCartesInternes(j).add(c);
        actualiserPremierJoueurComplet();
    }

    /**
     * Indique si un mode de combat est actif sur la borne.
     *
     * @param mode le mode recherché
     * @return {@code true} si une carte de ce mode est posée sur la borne
     */
    public boolean possedeModeCombat(ModeCombat mode) {
        for (CarteModeCombat c : cartesModeCombat) {
            if (c.getType() == mode) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pose une carte mode de combat sur la borne.
     *
     * @param c la carte mode de combat
     * @return {@code true} si la carte a été posée
     */
    public boolean poserModeCombat(CarteModeCombat c) {
        if (c == null || proprietaire != null) {
            return false;
        }
        if (joueur1 == null || joueur2 == null) {
            return false;
        }
        if (c.getType() == null || c.getType() == ModeCombat.NORMAL) {
            return false;
        }
        if (possedeModeCombat(c.getType())) {
            return false;
        }
        cartesModeCombat.add(c);
        if (c.getType() == ModeCombat.COMBAT_DE_BOUE) {
            capaciteParCote = CAPACITE_COMBAT_DE_BOUE;
        }
        actualiserPremierJoueurComplet();
        return true;
    }

    /**
     * Protège les cartes d'un joueur sur cette borne contre la Banshee et le
     * Traître (extension Rempart).
     *
     * @param j le joueur protégé
     * @return {@code true} si la protection a été posée
     */
    public boolean proteger(Joueur j) {
        if (proprietaire != null || j == null || coteProtege != null) {
            return false;
        }
        if (j != joueur1 && j != joueur2) {
            return false;
        }
        coteProtege = j;
        return true;
    }

    /**
     * Retourne le joueur dont les cartes sont protégées par un Rempart.
     *
     * @return le joueur protégé, ou {@code null} s'il n'y a pas de Rempart
     */
    public Joueur getCoteProtege() {
        return coteProtege;
    }

    /**
     * Indique si les cartes d'un joueur sont protégées sur cette borne.
     *
     * @param j le joueur
     * @return {@code true} si le côté du joueur est protégé par un Rempart
     */
    public boolean estProtegee(Joueur j) {
        return j != null && j == coteProtege;
    }

    /**
     * Retire une carte du côté d'un joueur (effet d'une carte Tactique).
     *
     * @param c la carte à retirer
     * @param j le joueur dont la carte est retirée
     * @return {@code true} si la carte a été retirée
     */
    public boolean retirer(Carte c, Joueur j) {
        if (proprietaire != null || c == null || j == null) {
            return false;
        }
        if (j != joueur1 && j != joueur2) {
            return false;
        }
        boolean retiree = getCartesInternes(j).remove(c);
        if (retiree) {
            actualiserPremierJoueurComplet();
        }
        return retiree;
    }

    private void actualiserPremierJoueurComplet() {
        if (premierJoueurComplet != null
                && !estComplete(premierJoueurComplet)) {
            premierJoueurComplet = null;
        }
        if (premierJoueurComplet == null) {
            if (estComplete(joueur1)) {
                premierJoueurComplet = joueur1;
            } else if (estComplete(joueur2)) {
                premierJoueurComplet = joueur2;
            }
        }
    }

    /**
     * Indique si un joueur peut revendiquer la borne, sans la revendiquer.
     *
     * <p>Deux cas : si l'adversaire a lui aussi une combinaison complète, la
     * meilleure combinaison l'emporte (en cas d'égalité, le premier joueur qui
     * a complété la borne). Sinon, la revendication est anticipée : elle n'est
     * possible que si aucune carte encore inconnue ne permet à l'adversaire de
     * battre le joueur.</p>
     *
     * @param j le joueur qui revendique
     * @param cartesDisponibles les cartes que l'adversaire pourrait encore
     *        poser (pioches et mains)
     * @return {@code true} si le joueur peut revendiquer la borne
     */
    public boolean peutRevendiquer(Joueur j, List<Carte> cartesDisponibles) {
        if (proprietaire != null || j == null) {
            return false;
        }
        if (j != joueur1 && j != joueur2) {
            return false;
        }
        if (!estComplete(j)) {
            return false;
        }
        Set<ModeCombat> modesCombat = getModesCombat();
        Joueur adversaire = getAdversaire(j);
        EvaluateurCombinaison evaluateur = new EvaluateurCombinaison();
        Combinaison combinaisonJoueur = evaluateur.evaluer(getCartes(j), modesCombat);

        // Cas 1 : revendication classique
        if (estComplete(adversaire)) {
            Combinaison combinaisonAdversaire = evaluateur.evaluer(
                    getCartes(adversaire), modesCombat);
            int resultat = evaluateur.comparer(combinaisonJoueur, combinaisonAdversaire);
            return resultat > 0 || (resultat == 0 && premierJoueurComplet == j);
        }

        // Cas 2 : revendication anticipée
        if (cartesDisponibles == null) {
            return false;
        }
        List<Carte> cartesPossibles = new ArrayList<>(cartesDisponibles);
        // Enlève la carte Joker des cartes disponibles si une carte Joker a déjà  été jouée
        if (adversaire.aDejaJoueJoker()) {
            cartesPossibles.removeIf(c ->
                    c instanceof TroupeElite
                    && ((TroupeElite) c).getType() == TypeTroupeElite.JOKER);
        }
        boolean adversairePeutGagner = evaluateur.peutBattre(
                combinaisonJoueur, getCartes(adversaire), cartesPossibles, modesCombat);
        return !adversairePeutGagner;
    }

    /**
     * Revendique la borne pour un joueur si les conditions sont remplies.
     *
     * @param j le joueur qui revendique
     * @param cartesDisponibles les cartes que l'adversaire pourrait encore
     *        poser (pioches et mains)
     * @return {@code true} si la borne a été revendiquée
     * @see #peutRevendiquer(Joueur, List)
     */
    public boolean revendiquer(Joueur j, List<Carte> cartesDisponibles) {
        if (!peutRevendiquer(j, cartesDisponibles)) {
            return false;
        }
        if (j instanceof JoueurVirtuel) {
            EvaluateurCombinaison evaluateur = new EvaluateurCombinaison();
            evaluateur.evaluer(getCartes(j), getModesCombat(), true);
        } else {
            for (Carte carte : getCartes(j)) {
                if (carte instanceof TroupeElite
                        && !((TroupeElite) carte).estConfiguree()) {
                    return false;
                }
            }
        }
        proprietaire = j;
        return true;
    }

    /**
     * Retourne le numéro de la borne.
     *
     * @return le numéro, entre 1 et 9
     */
    public int getNumero() {
        return numero;
    }

    /**
     * Retourne les cartes du premier joueur.
     *
     * @return les cartes du côté du joueur 1
     */
    public List<Carte> getCartesJ1() {
        return Collections.unmodifiableList(cartesJ1);
    }

    /**
     * Retourne les cartes du second joueur.
     *
     * @return les cartes du côté du joueur 2
     */
    public List<Carte> getCartesJ2() {
        return Collections.unmodifiableList(cartesJ2);
    }

    /**
     * Retourne le joueur qui a revendiqué la borne.
     *
     * @return le propriétaire, ou {@code null} si la borne est libre
     */
    public Joueur getProprietaire() {
        return proprietaire;
    }

    /**
     * Retourne le nombre de cartes requis de chaque côté.
     *
     * @return 3 en règle normale, 4 avec le Combat de boue
     */
    public int getCapaciteParCote() {
        return capaciteParCote;
    }

    /**
     * Retourne les modes de combat actifs sur la borne.
     *
     * @return les modes actifs, ou {@link ModeCombat#NORMAL} s'il n'y en a aucun
     */
    public Set<ModeCombat> getModesCombat() {
        Set<ModeCombat> modes = new HashSet<>();
        for (CarteModeCombat c : cartesModeCombat) {
            modes.add(c.getType());
        }
        if (modes.isEmpty()) {
            modes.add(ModeCombat.NORMAL);
        }
        return modes;
    }

    /**
     * Retourne le premier joueur à avoir complété sa combinaison.
     *
     * @return ce joueur, ou {@code null} si personne n'a complété la borne
     */
    public Joueur getPremierJoueurComplet() {
        return premierJoueurComplet;
    }

    /**
     * Indique si la borne a été revendiquée.
     *
     * @return {@code true} si la borne a un propriétaire
     */
    public boolean estRevendiquee() {
        return proprietaire != null;
    }

    /**
     * Retourne les cartes mode de combat posées sur la borne.
     *
     * @return les cartes mode de combat
     */
    public List<CarteModeCombat> getCartesModeCombat() {
        return Collections.unmodifiableList(cartesModeCombat);
    }
}
