package package_joueur;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import package_carte.Carte;
import package_carte.TypePioche;
import package_plateau.Borne;

/**
 * Action choisie par un joueur pour son tour : poser une carte Clan, jouer une
 * carte Tactique ou passer.
 *
 * <p>Une action est immuable. Les choix supplémentaires que demandent
 * certaines cartes Tactique (carte visée, borne de destination, pioches du
 * Chasseur de tête) s'ajoutent avec {@link #avecCible(Carte, Borne)} et
 * {@link #avecSourcesPioche(List)}. Ainsi, le moteur du jeu ne dépend ni de
 * la console ni d'une interface graphique : il reçoit simplement une action
 * complète.</p>
 */
public class ActionJeu {

    private final TypeAction type;
    private final Carte carte;
    private final Borne borne;
    private final Carte carteCible;
    private final Borne borneDestination;
    private final List<TypePioche> sourcesPioche;

    private ActionJeu(TypeAction type, Carte carte, Borne borne, Carte carteCible,
            Borne borneDestination, List<TypePioche> sourcesPioche) {
        this.type = type;
        this.carte = carte;
        this.borne = borne;
        this.carteCible = carteCible;
        this.borneDestination = borneDestination;
        List<TypePioche> copie = new ArrayList<>();
        if (sourcesPioche != null) {
            copie.addAll(sourcesPioche);
        }
        this.sourcesPioche = Collections.unmodifiableList(copie);
    }

    /**
     * Crée une action qui joue une carte.
     *
     * @param type {@link TypeAction#POSER_CARTE} ou {@link TypeAction#JOUER_TACTIQUE}
     * @param carte la carte jouée
     * @param borne la borne visée, ou {@code null} si la carte n'en demande pas
     * @return l'action correspondante
     * @throws IllegalArgumentException si le type est invalide, si la carte
     *         est nulle ou si une carte Clan est posée sans borne
     */
    public static ActionJeu jouer(TypeAction type, Carte carte, Borne borne) {
        if (type == null || type == TypeAction.PASSER) {
            throw new IllegalArgumentException("Type d'action invalide pour jouer une carte.");
        }
        if (carte == null) {
            throw new IllegalArgumentException("Une carte est requise pour jouer.");
        }
        if (type == TypeAction.POSER_CARTE && borne == null) {
            throw new IllegalArgumentException("Une borne est requise pour poser une carte.");
        }
        return new ActionJeu(type, carte, borne, null, null, new ArrayList<TypePioche>());
    }

    /**
     * Crée une action qui passe le tour.
     *
     * @return l'action « passer »
     */
    public static ActionJeu passer() {
        return new ActionJeu(TypeAction.PASSER, null, null, null, null,
                new ArrayList<TypePioche>());
    }

    /**
     * Retourne une copie de l'action avec une carte visée et une borne de
     * destination (Stratège, Banshee, Traître).
     *
     * @param nouvelleCarteCible la carte visée par la ruse
     * @param nouvelleDestination la borne de destination, ou {@code null}
     * @return la nouvelle action
     */
    public ActionJeu avecCible(Carte nouvelleCarteCible, Borne nouvelleDestination) {
        return new ActionJeu(type, carte, borne, nouvelleCarteCible,
                nouvelleDestination, sourcesPioche);
    }

    /**
     * Retourne une copie de l'action avec les pioches choisies pour le
     * Chasseur de tête.
     *
     * @param sources les pioches dans lesquelles piocher, une par carte
     * @return la nouvelle action
     */
    public ActionJeu avecSourcesPioche(List<TypePioche> sources) {
        return new ActionJeu(type, carte, borne, carteCible, borneDestination, sources);
    }

    /**
     * Retourne le type de l'action.
     *
     * @return le type de l'action
     */
    public TypeAction getType() {
        return type;
    }

    /**
     * Retourne la carte jouée.
     *
     * @return la carte jouée, ou {@code null} si le joueur passe
     */
    public Carte getCarte() {
        return carte;
    }

    /**
     * Retourne la borne visée par l'action.
     *
     * @return la borne visée, ou {@code null} si l'action n'en a pas
     */
    public Borne getBorne() {
        return borne;
    }

    /**
     * Retourne la carte visée par une ruse.
     *
     * @return la carte visée, ou {@code null}
     */
    public Carte getCarteCible() {
        return carteCible;
    }

    /**
     * Retourne la borne de destination d'une carte déplacée par une ruse.
     *
     * @return la borne de destination, ou {@code null} (par exemple pour une
     *         défausse)
     */
    public Borne getBorneDestination() {
        return borneDestination;
    }

    /**
     * Retourne les pioches choisies pour le Chasseur de tête.
     *
     * @return les pioches choisies (liste vide pour les autres actions)
     */
    public List<TypePioche> getSourcesPioche() {
        return sourcesPioche;
    }

    @Override
    public String toString() {
        if (type == TypeAction.PASSER) {
            return "passe son tour";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(type == TypeAction.POSER_CARTE ? "pose " : "joue ").append(carte);
        if (borne != null) {
            sb.append(" sur la borne ").append(borne.getNumero());
        }
        if (carteCible != null) {
            sb.append(" (cible : ").append(carteCible).append(")");
        }
        if (borneDestination != null) {
            sb.append(" vers la borne ").append(borneDestination.getNumero());
        }
        return sb.toString();
    }
}
