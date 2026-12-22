package package_joueur;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import package_carte.Carte;
import package_carte.CarteClan;
import package_carte.CarteRuse;
import package_carte.TroupeElite;
import package_carte.TypePioche;
import package_carte.TypeRuse;
import package_combinaison.Combinaison;
import package_combinaison.EvaluateurCombinaison;
import package_combinaison.TypeCombinaison;
import package_jeu.Partie;
import package_plateau.Borne;

/**
 * Base commune des stratégies de joueurs virtuels.
 *
 * <p>Elle choisit, parmi toutes les cartes Clan et troupes d'élite de la main
 * et toutes les bornes où elles peuvent être posées, le couple (carte, borne)
 * dont le score est le plus élevé. Les stratégies concrètes se distinguent
 * en ajoutant un bonus à certaines bornes ({@link #bonusBorne}) ou en
 * jouant des cartes Tactique supplémentaires.</p>
 *
 * <p>Le score d'un coup est :</p>
 * <ul>
 * <li>si la borne n'est pas complétée : la valeur des cartes plus des bonus
 *     pour les couleurs identiques et les valeurs identiques ou voisines ;</li>
 * <li>si la borne est complétée : la force de la combinaison obtenue, avec un
 *     gros bonus si elle bat la combinaison complète de l'adversaire et un
 *     gros malus sinon.</li>
 * </ul>
 */
public abstract class StrategieBase implements Strategie {

    private static final long serialVersionUID = 1L;
    private static final int POINTS_PAR_NIVEAU_COMBINAISON = 100;
    private static final int BONUS_BORNE_GAGNEE = 1000;
    private static final int BONUS_MEME_COULEUR = 6;
    private static final int BONUS_MEME_VALEUR = 9;
    private static final int BONUS_VALEURS_VOISINES = 7;
    private static final int BONUS_VALEURS_PROCHES = 3;
    private static final int BONUS_TROUPE_ELITE = 6;
    private static final int BONUS_CONCENTRATION = 4;

    private final Random hasard = new Random();

    /**
     * Initialise la base d'une stratégie. Utilisé par les stratégies
     * concrètes uniquement.
     */
    protected StrategieBase() {
        super();
    }

    @Override
    public ActionJeu choisirAction(Partie partie, Joueur joueur) {
        ActionJeu ruse = essayerRusePioche(partie, joueur);
        if (ruse != null) {
            return ruse;
        }
        Carte meilleureCarte = null;
        Borne meilleureBorne = null;
        int meilleurScore = Integer.MIN_VALUE;
        int nbEgalites = 0;

        for (Carte carte : joueur.getMain()) {
            if (!(carte instanceof CarteClan) && !(carte instanceof TroupeElite)) {
                continue;
            }
            for (Borne borne : partie.getBornesCibles(joueur, carte)) {
                int score = evaluerPose(partie, joueur, carte, borne)
                        + bonusBorne(partie, joueur, borne);

                if (score > meilleurScore) {
                    meilleurScore = score;
                    meilleureCarte = carte;
                    meilleureBorne = borne;
                    nbEgalites = 1;
                } else if (score == meilleurScore) {
                    nbEgalites++;
                    if (hasard.nextInt(nbEgalites) == 0) {
                        meilleureCarte = carte;
                        meilleureBorne = borne;
                    }
                }
            }
        }

        if (meilleureCarte == null) {
            return ActionJeu.passer();
        }
        TypeAction type = (meilleureCarte instanceof CarteClan)
                ? TypeAction.POSER_CARTE : TypeAction.JOUER_TACTIQUE;
        return ActionJeu.jouer(type, meilleureCarte, meilleureBorne);
    }
    
    /**
     * Retourne la probabilité de choisir la pioche Tactique (25%).
     *
     * @return la probabilité en pourcentage
     */
    protected int probabilitePiocheTactique() {
        return 25;
    }

    @Override
    public TypePioche choisirPioche(Partie partie, Joueur joueur) {
        List<TypePioche> possibles = partie.getTypesPiochePossibles();
        if (possibles.isEmpty()) {
            return null;
        }
        if (possibles.contains(TypePioche.TACTIQUE)
                && hasard.nextInt(100) < probabilitePiocheTactique()) {
            return TypePioche.TACTIQUE;
        }
        return possibles.get(0);
    }

    @Override
    public List<Borne> choisirRevendications(Partie partie, Joueur joueur) {
        return partie.getBornesRevendicables(joueur);
    }

    /**
     * Bonus ajouté au score de tous les coups joués sur une borne. Par défaut
     * aucune borne n'est privilégiée.
     *
     * @param partie la partie en cours
     * @param joueur le joueur virtuel
     * @param borne la borne évaluée
     * @return le bonus de la borne
     */
    protected int bonusBorne(Partie partie, Joueur joueur, Borne borne) {
        return 0;
    }

    /**
     * Évalue le score d'une pose de carte sur une borne.
     *
     * @param partie la partie en cours
     * @param joueur le joueur virtuel
     * @param carte la carte posée
     * @param borne la borne visée
     * @return le score du coup (plus il est grand, meilleur est le coup)
     */
    protected int evaluerPose(Partie partie, Joueur joueur, Carte carte, Borne borne) {
        List<Carte> cartes = new ArrayList<>(borne.getCartes(joueur));
        cartes.add(carte);

        if (cartes.size() < borne.getCapaciteParCote()) {
            return evaluerPotentiel(cartes) + BONUS_CONCENTRATION * (cartes.size() - 1);
        }

        EvaluateurCombinaison evaluateur = new EvaluateurCombinaison();
        Combinaison combinaison = evaluateur.evaluer(cartes, borne.getModesCombat());
        int niveau = TypeCombinaison.values().length - combinaison.getType().ordinal();
        int score = POINTS_PAR_NIVEAU_COMBINAISON * niveau + combinaison.getSomme();

        Joueur adversaire = partie.getAdversaire(joueur);
        if (borne.estComplete(adversaire)) {
            Combinaison adverse = evaluateur.evaluer(
                    borne.getCartes(adversaire), borne.getModesCombat());
            if (evaluateur.comparer(combinaison, adverse) > 0) {
                score += BONUS_BORNE_GAGNEE;
            } else {
                score -= BONUS_BORNE_GAGNEE;
            }
        }
        return score;
    }

    /**
     * Évalue le potentiel d'une combinaison encore incomplète.
     *
     * @param cartes les cartes déjà posées, y compris la nouvelle
     * @return un score d'autant plus élevé que les cartes sont fortes et
     *         qu'elles forment le début d'une bonne combinaison
     */
    protected int evaluerPotentiel(List<Carte> cartes) {
        int score = 0;
        for (Carte c : cartes) {
            score += valeurEstimee(c);
        }
        for (int i = 0; i < cartes.size(); i++) {
            for (int k = i + 1; k < cartes.size(); k++) {
                score += bonusPaire(cartes.get(i), cartes.get(k));
            }
        }
        return score;
    }

    private int bonusPaire(Carte a, Carte b) {
        if (a instanceof TroupeElite || b instanceof TroupeElite) {
            return BONUS_TROUPE_ELITE;
        }
        CarteClan x = (CarteClan) a;
        CarteClan y = (CarteClan) b;
        int bonus = 0;
        if (x.getCouleur() == y.getCouleur()) {
            bonus += BONUS_MEME_COULEUR;
        }
        int ecart = Math.abs(x.getValeur() - y.getValeur());
        if (ecart == 0) {
            bonus += BONUS_MEME_VALEUR;
        } else if (ecart == 1) {
            bonus += BONUS_VALEURS_VOISINES;
        } else if (ecart == 2) {
            bonus += BONUS_VALEURS_PROCHES;
        }
        return bonus;
    }

    /**
     * Estime la valeur d'une carte posée. Pour une troupe d'élite, c'est la
     * moyenne des valeurs qu'elle peut prendre.
     *
     * @param carte la carte évaluée
     * @return la valeur estimée de la carte
     */
    protected int valeurEstimee(Carte carte) {
        if (carte instanceof CarteClan) {
            return ((CarteClan) carte).getValeur();
        }
        if (carte instanceof TroupeElite) {
            int[] valeurs = ((TroupeElite) carte).getValeursPossibles();
            int somme = 0;
            for (int valeur : valeurs) {
                somme += valeur;
            }
            return somme / valeurs.length;
        }
        return 0;
    }

    private ActionJeu essayerRusePioche(Partie partie, Joueur joueur) {
        for (Carte carte : joueur.getMain()) {
            if (!(carte instanceof CarteRuse)
                    || !partie.peutJouer(joueur, carte)) {
                continue;
            }
            CarteRuse ruse = (CarteRuse) carte;
            if (ruse.getType() == TypeRuse.RAVITAILLEMENT) {
                return ActionJeu.jouer(
                        TypeAction.JOUER_TACTIQUE, ruse, null);
            }
            if (ruse.getType() == TypeRuse.CHASSEUR_DE_TETE) {
                int clan = partie.getPiocheClan().getNombreCartes();
                // peutJouer garantit qu'il reste au moins trois cartes
                List<TypePioche> sources = new ArrayList<>();
                for (int i = 0; i < Partie.NB_PIOCHES_CHASSEUR; i++) {
                    if (clan > 0) {
                        sources.add(TypePioche.CLAN);
                        clan--;
                    } else {
                        sources.add(TypePioche.TACTIQUE);
                    }
                }
                return ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ruse, null)
                        .avecSourcesPioche(sources);
            }
        }
        return null;
    }

    /**
     * Indique si cette stratégie sait jouer une carte : les cartes qu'elle ne
     * joue pas sont remises en premier sous la pioche après un Chasseur de tête.
     *
     * @param carte la carte testée
     * @return {@code true} si la stratégie peut jouer cette carte
     */
    protected boolean estCarteSupportee(Carte carte) {
        if (carte instanceof CarteClan
                || carte instanceof TroupeElite) {
            return true;
        }
        if (carte instanceof CarteRuse) {
            TypeRuse type = ((CarteRuse) carte).getType();
            return type == TypeRuse.CHASSEUR_DE_TETE
                    || type == TypeRuse.RAVITAILLEMENT;
        }
        return false;
    }

    @Override
    public Carte choisirCarteARemettre(Joueur joueur) {
        Carte moinsUtile = null;
        int minimum = Integer.MAX_VALUE;
        for (Carte carte : joueur.getMain()) {
            int score;
            if (!estCarteSupportee(carte)
                    || (TroupeElite.estJoker(carte) && joueur.aDejaJoueJoker())) {
                score = 0;
            } else if (carte instanceof CarteClan) {
                score = valeurEstimee(carte);
            } else {
                score = 10;
            }
            if (score < minimum) {
                minimum = score;
                moinsUtile = carte;
            }
        }
        return moinsUtile;
    }
}
