package package_combinaison;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import package_carte.Carte;
import package_carte.CarteEvaluable;
import package_carte.Couleur;
import package_carte.TroupeElite;
import package_carte.TypeTroupeElite;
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
    
    private static class ResultatEvaluation {
        private Combinaison meilleure;
        private List<Couleur> couleurs;
        private List<Integer> valeurs;
    }
    
    public Combinaison evaluer(List<Carte> cartes,
            Set<ModeCombat> modesCombat) {

        return evaluer(cartes, modesCombat, false);
    }
    
    public Combinaison evaluer(List<Carte> cartes,
            Set<ModeCombat> modesCombat, boolean enregistrerChoix) {

        if (cartes == null || modesCombat == null) {
            throw new IllegalArgumentException("Paramètres invalides");
        }

        if (cartes.size() != getCapacite(modesCombat)) {
            throw new IllegalArgumentException(
                    "Combinaison incomplète ou invalide");
        }

        ResultatEvaluation resultat = new ResultatEvaluation();
        chercherMeilleureCombinaison(cartes, new ArrayList<>(),
                new ArrayList<>(), modesCombat, 0,
                resultat, enregistrerChoix);
        if (enregistrerChoix) {
            for (int i = 0; i < cartes.size(); i++) {

                if (cartes.get(i) instanceof TroupeElite) {

                    TroupeElite troupe = (TroupeElite) cartes.get(i);

                    if (!troupe.estConfiguree()) {
                        troupe.choisirCouleur(resultat.couleurs.get(i));
                        troupe.choisirValeur(resultat.valeurs.get(i));
                    }
                }
            }
        }

        return resultat.meilleure;
    }

    private int getCapacite(Set<ModeCombat> modesCombat) {
        if (modesCombat.contains(ModeCombat.COMBAT_DE_BOUE)) {
            return CAPACITE_COMBAT_DE_BOUE;
        }
        return CAPACITE_NORMALE;
    }

    private void chercherMeilleureCombinaison(List<Carte> cartes,
            List<Couleur> couleurs, List<Integer> valeurs,
            Set<ModeCombat> modesCombat, int indice,
            ResultatEvaluation resultat, boolean enregistrerChoix) {
    	
        // Cas d'arrêt : toutes les cartes ont été traitées
        if (indice == cartes.size()) {
            Combinaison combinaison = evaluerCombinaison(
                    couleurs, valeurs, modesCombat);
            if (resultat.meilleure == null
                    || comparer(combinaison, resultat.meilleure) > 0) {
                resultat.meilleure = combinaison;
                if (enregistrerChoix) {
                    resultat.couleurs = new ArrayList<>(couleurs);
                    resultat.valeurs = new ArrayList<>(valeurs);
                }
            }
            return;
        }
        Carte carte = cartes.get(indice);

        // Cas 1 : troupe d'élite non configurée
        if (carte instanceof TroupeElite
                && !((TroupeElite) carte).estConfiguree()) {
            TroupeElite troupe = (TroupeElite) carte;
            for (Couleur couleur : Couleur.values()) {
                for (int valeur : troupe.getValeursPossibles()) {
                    couleurs.add(couleur);
                    valeurs.add(valeur);

                    chercherMeilleureCombinaison(
                            cartes, couleurs, valeurs, modesCombat,
                            indice + 1, resultat, enregistrerChoix);

                    couleurs.remove(couleurs.size() - 1);
                    valeurs.remove(valeurs.size() - 1);
                }
            }
            return;
        }

        // Cas 2 : carte Clan ou troupe d'élite déjà configurée
        if (!(carte instanceof CarteEvaluable)) {
            throw new IllegalArgumentException("Carte non évaluable");
        }
        CarteEvaluable carteEvaluable = (CarteEvaluable) carte;
        couleurs.add(carteEvaluable.getCouleur());
        valeurs.add(carteEvaluable.getValeur());

        chercherMeilleureCombinaison(
                cartes, couleurs, valeurs, modesCombat,
                indice + 1, resultat, enregistrerChoix);

        couleurs.remove(couleurs.size() - 1);
        valeurs.remove(valeurs.size() - 1);
    }

    private Combinaison evaluerCombinaison(List<Couleur> couleurs,
            List<Integer> valeurs, Set<ModeCombat> modesCombat) {

        int somme = calculerSomme(valeurs);

        // Colin-Maillard : seule la somme compte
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
        Couleur premiereCouleur = couleurs.get(0);
        for (Couleur couleur : couleurs) {
            if (couleur != premiereCouleur) {
                return false;
            }
        }
        return true;
    }

    private boolean memeValeur(List<Integer> valeurs) {
        int premiereValeur = valeurs.get(0);
        for (int valeur : valeurs) {
            if (valeur != premiereValeur) {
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

    private int getPuissance(TypeCombinaison type) {
        switch (type) {
            case SUITE_COULEUR:
                return 5;
            case BRELAN:
                return 4;
            case COULEUR:
                return 3;
            case SUITE:
                return 2;
            case SOMME:
                return 1;
            default:
                throw new IllegalArgumentException("Type de combinaison inconnu");
        }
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
        int puissanceA = getPuissance(a.getType());
        int puissanceB = getPuissance(b.getType());

        if (puissanceA != puissanceB) {
            return Integer.compare(puissanceA, puissanceB);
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

        // Cas d'arrêt : combinaison complète
        if (simulation.size() == capacite) {
            Combinaison combinaisonSimulee = evaluer(simulation, modesCombat);
            return comparer(combinaisonSimulee, cible) > 0;
        }

        // Vérifier s'il reste suffisamment de cartes
        int cartesManquantes = capacite - simulation.size();
        if (cartesDisponibles.size() - debut < cartesManquantes) {
            return false;
        }

        // Tester les cartes disponibles
        for (int i = debut; i < cartesDisponibles.size(); i++) {
            Carte c = cartesDisponibles.get(i);

            if (!(c instanceof CarteEvaluable)) {
                continue;
            }
            if (simulation.contains(c)) {
                continue;
            }
            if (estJoker(c) && contientJoker(simulation)) {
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

    private boolean estJoker(Carte c) {
        return c instanceof TroupeElite
                && ((TroupeElite) c).getType() == TypeTroupeElite.JOKER;
    }

    private boolean contientJoker(List<Carte> cartes) {
        for (Carte c : cartes) {
            if (estJoker(c)) {
                return true;
            }
        }
        return false;
    }
}
