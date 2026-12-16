package package_combinaison;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import package_carte.Carte;
import package_carte.CarteClan;
import package_carte.Couleur;
import package_carte.TroupeElite;
import package_plateau.ModeCombat;

/**
 * Évalue et compare les combinaisons de cartes posées devant une borne.
 *
 * <p>Les troupes d'élite sont traitées comme des jokers : l'évaluateur essaie
 * toutes les couleurs et valeurs autorisées et retient la meilleure
 * combinaison.</p>
 */
public class EvaluateurCombinaison {

    private static final int CAPACITE_NORMALE = 3;
    private static final int CAPACITE_COMBAT_DE_BOUE = 4;

    /**
     * Crée un évaluateur de combinaisons. Il ne mémorise aucun état.
     */
    public EvaluateurCombinaison() {
    }

    /**
     * Évalue une combinaison complète.
     *
     * @param cartes les cartes d'un côté de la borne
     * @param modesCombat les modes de combat actifs sur la borne (ensemble
     *        vide en règles normales)
     * @return la meilleure combinaison réalisable avec ces cartes
     * @throws IllegalArgumentException si les paramètres sont invalides ou si
     *         le nombre de cartes ne correspond pas au mode de combat
     */
    public Combinaison evaluer(List<Carte> cartes, Set<ModeCombat> modesCombat) {
        if (cartes == null || modesCombat == null) {
            throw new IllegalArgumentException("Paramètres invalides");
        }
        if (cartes.size() != getCapacite(modesCombat)) {
            throw new IllegalArgumentException("Combinaison incomplète ou invalide");
        }
        return chercherMeilleureCombinaison(cartes, new ArrayList<Couleur>(),
                new ArrayList<Integer>(), modesCombat, 0);
    }

    private int getCapacite(Set<ModeCombat> modesCombat) {
        if (modesCombat.contains(ModeCombat.COMBAT_DE_BOUE)) {
            return CAPACITE_COMBAT_DE_BOUE;
        }
        return CAPACITE_NORMALE;
    }

    private Combinaison chercherMeilleureCombinaison(List<Carte> cartes,
            List<Couleur> couleurs, List<Integer> valeurs,
            Set<ModeCombat> modesCombat, int indice) {

        if (indice == cartes.size()) {
            return evaluerCombinaison(couleurs, valeurs, modesCombat);
        }

        Carte carte = cartes.get(indice);

        if (carte instanceof TroupeElite) {
            TroupeElite troupe = (TroupeElite) carte;
            Combinaison meilleure = null;

            for (Couleur couleur : Couleur.values()) {
                for (int valeur : troupe.getValeursPossibles()) {
                    couleurs.add(couleur);
                    valeurs.add(valeur);

                    Combinaison resultat = chercherMeilleureCombinaison(
                            cartes, couleurs, valeurs, modesCombat, indice + 1);

                    couleurs.remove(couleurs.size() - 1);
                    valeurs.remove(valeurs.size() - 1);

                    if (meilleure == null || comparer(resultat, meilleure) > 0) {
                        meilleure = resultat;
                    }
                }
            }
            return meilleure;
        }

        if (!(carte instanceof CarteClan)) {
            throw new IllegalArgumentException("Carte non évaluable");
        }

        CarteClan clan = (CarteClan) carte;
        couleurs.add(clan.getCouleur());
        valeurs.add(clan.getValeur());

        Combinaison resultat = chercherMeilleureCombinaison(
                cartes, couleurs, valeurs, modesCombat, indice + 1);

        couleurs.remove(couleurs.size() - 1);
        valeurs.remove(valeurs.size() - 1);

        return resultat;
    }

    private Combinaison evaluerCombinaison(List<Couleur> couleurs,
            List<Integer> valeurs, Set<ModeCombat> modesCombat) {

        int somme = calculerSomme(valeurs);

        if (modesCombat.contains(ModeCombat.COLIN_MAILLARD)) {
            return new Combinaison(TypeCombinaison.SOMME, somme);
        }

        boolean couleurIdentique = memeCouleur(couleurs);
        boolean valeurIdentique = memeValeur(valeurs);
        boolean suite = estSuite(valeurs);

        if (couleurIdentique && suite) {
            return new Combinaison(TypeCombinaison.SUITE_COULEUR, somme);
        }
        if (valeurIdentique) {
            return new Combinaison(TypeCombinaison.BRELAN, somme);
        }
        if (couleurIdentique) {
            return new Combinaison(TypeCombinaison.COULEUR, somme);
        }
        if (suite) {
            return new Combinaison(TypeCombinaison.SUITE, somme);
        }
        return new Combinaison(TypeCombinaison.SOMME, somme);
    }

    private boolean memeCouleur(List<Couleur> couleurs) {
        for (Couleur couleur : couleurs) {
            if (couleur != couleurs.get(0)) {
                return false;
            }
        }
        return true;
    }

    private boolean memeValeur(List<Integer> valeurs) {
        for (int valeur : valeurs) {
            if (valeur != valeurs.get(0)) {
                return false;
            }
        }
        return true;
    }

    private boolean estSuite(List<Integer> valeurs) {
        List<Integer> valeursTriees = new ArrayList<>(valeurs);
        Collections.sort(valeursTriees);

        for (int i = 1; i < valeursTriees.size(); i++) {
            if (valeursTriees.get(i) != valeursTriees.get(i - 1) + 1) {
                return false;
            }
        }
        return true;
    }

    private int calculerSomme(List<Integer> valeurs) {
        int somme = 0;
        for (int valeur : valeurs) {
            somme += valeur;
        }
        return somme;
    }

    /**
     * Compare deux combinaisons : d'abord leur type, puis leur somme.
     *
     * @param a la première combinaison
     * @param b la seconde combinaison
     * @return un entier négatif, nul ou positif selon que {@code a} est plus
     *         faible, égale ou plus forte que {@code b}
     */
    public int comparer(Combinaison a, Combinaison b) {
        // Les types sont déclarés du plus fort au plus faible.
        int ordre = Integer.compare(b.getType().ordinal(), a.getType().ordinal());
        if (ordre != 0) {
            return ordre;
        }
        return Integer.compare(a.getSomme(), b.getSomme());
    }

    /**
     * Revendication anticipée : vérifie si l'adversaire peut encore battre une
     * combinaison en complétant ses cartes avec des cartes encore inconnues.
     *
     * @param cible la combinaison complète du joueur qui revendique
     * @param cartesAdversaire les cartes déjà posées par l'adversaire
     * @param cartesDisponibles les cartes que l'adversaire pourrait encore poser
     * @param modesCombat les modes de combat actifs sur la borne
     * @return {@code true} s'il existe une façon de battre {@code cible}
     * @throws IllegalArgumentException si les paramètres sont invalides
     */
    public boolean peutBattre(Combinaison cible, List<Carte> cartesAdversaire,
            List<Carte> cartesDisponibles, Set<ModeCombat> modesCombat) {

        if (cible == null || cartesAdversaire == null
                || cartesDisponibles == null || modesCombat == null) {
            throw new IllegalArgumentException("Paramètres invalides");
        }

        int capacite = getCapacite(modesCombat);
        if (cartesAdversaire.size() > capacite) {
            throw new IllegalArgumentException("Nombre de cartes invalide");
        }

        List<Carte> simulation = new ArrayList<>(cartesAdversaire);
        return chercherCombinaison(cible, simulation, cartesDisponibles,
                modesCombat, capacite, 0);
    }

    private boolean chercherCombinaison(Combinaison cible, List<Carte> simulation,
            List<Carte> cartesDisponibles, Set<ModeCombat> modesCombat,
            int capacite, int debut) {

        if (simulation.size() == capacite) {
            return comparer(evaluer(simulation, modesCombat), cible) > 0;
        }

        int cartesManquantes = capacite - simulation.size();
        if (cartesDisponibles.size() - debut < cartesManquantes) {
            return false;
        }

        for (int i = debut; i < cartesDisponibles.size(); i++) {
            Carte c = cartesDisponibles.get(i);

            if (!(c instanceof CarteClan) && !(c instanceof TroupeElite)) {
                continue;
            }
            if (simulation.contains(c)) {
                continue;
            }
            if (TroupeElite.estJoker(c) && contientJoker(simulation)) {
                continue;
            }

            simulation.add(c);
            boolean peutGagner = chercherCombinaison(cible, simulation,
                    cartesDisponibles, modesCombat, capacite, i + 1);
            simulation.remove(simulation.size() - 1);

            if (peutGagner) {
                return true;
            }
        }
        return false;
    }

    private boolean contientJoker(List<Carte> cartes) {
        for (Carte c : cartes) {
            if (TroupeElite.estJoker(c)) {
                return true;
            }
        }
        return false;
    }
}
