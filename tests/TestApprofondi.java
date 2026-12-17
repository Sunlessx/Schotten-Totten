import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import package_carte.*;
import package_combinaison.*;
import package_jeu.*;
import package_joueur.*;
import package_plateau.*;

/**
 * Tests approfondis du moteur.
 *
 * <ol>
 * <li>Évaluateur comparé à une implémentation de référence écrite à part.</li>
 * <li>Revendication anticipée comparée à une recherche exhaustive.</li>
 * <li>Parties aléatoires : à chaque étape, les règles sont recalculées par un
 * oracle indépendant (coups légaux, revendications, pioche, fin de manche,
 * score) et des invariants sont vérifiés (conservation des cartes, bornes
 * revendiquées figées, limites...). Des coups illégaux sont aussi tentés :
 * ils doivent être refusés sans modifier l'état.</li>
 * <li>Tests ciblés de quelques règles et mesure des pires cas.</li>
 * </ol>
 *
 * Les règles propres à cette version sont suivies : Ravitaillement sans limite
 * de main (8 cartes possibles), Chasseur de tête jouable seulement s'il reste
 * 3 cartes à piocher, couleur et valeur des troupes d'élite choisies par le
 * joueur humain au moment de revendiquer.
 *
 * Usage : java TestApprofondi [nbParties] [graine]
 */
public class TestApprofondi {

    interface Action { void run() throws Exception; }

    static int checks = 0;
    static int fails = 0;
    static final Map<String, Integer> echecs = new LinkedHashMap<>();
    static final Map<String, Integer> stats = new TreeMap<>();
    static Random rnd;
    static int nextId = 5000;
    static final long BUDGET_REFERENCE = 60000;

    static void check(boolean cond, String msg) {
        check(cond, msg, null);
    }

    static void check(boolean cond, String msg, String contexte) {
        checks++;
        if (!cond) {
            fails++;
            Integer n = echecs.get(msg);
            echecs.put(msg, n == null ? 1 : n + 1);
            if (n == null) {
                System.out.println("ECHEC: " + msg + (contexte == null ? "" : "\n    " + contexte));
            }
        }
    }

    static void stat(String cle) {
        Integer n = stats.get(cle);
        stats.put(cle, n == null ? 1 : n + 1);
    }

    /** L'action doit lever CoupInvalideException sans modifier l'état. */
    static void refuse(Partie p, String msg, Action a) {
        String avant = signature(p);
        checks++;
        try {
            a.run();
            fails++;
            compterEchec("accepte a tort : " + msg);
        } catch (CoupInvalideException e) {
            check(avant.equals(signature(p)), "etat modifie par un coup refuse : " + msg);
        } catch (Exception e) {
            fails++;
            compterEchec("mauvaise exception (" + e.getClass().getSimpleName() + ") : " + msg);
        }
    }

    static void compterEchec(String msg) {
        Integer n = echecs.get(msg);
        echecs.put(msg, n == null ? 1 : n + 1);
        if (n == null) {
            System.out.println("ECHEC: " + msg);
        }
    }

    static <T> T hasard(List<T> l) {
        return l.isEmpty() ? null : l.get(rnd.nextInt(l.size()));
    }

    static CarteClan clan(Couleur c, int v) {
        return new CarteClan(nextId++, c, v);
    }

    static String ids(List<? extends Carte> cartes) {
        StringBuilder sb = new StringBuilder("[");
        for (Carte c : cartes) {
            sb.append(c.getId()).append(',');
        }
        return sb.append(']').toString();
    }

    static Joueur[] joueurs(Partie p) {
        return new Joueur[] {p.getJoueur1(), p.getJoueur2()};
    }

    static int[] valeursRef(Carte c) {
        if (c instanceof CarteClan) {
            return new int[] {((CarteClan) c).getValeur()};
        }
        if (((TroupeElite) c).estConfiguree()) {
            return new int[] {((TroupeElite) c).getValeur()};
        }
        return valeursPossiblesRef(c);
    }

    static int[] valeursPossiblesRef(Carte c) {
        switch (((TroupeElite) c).getType()) {
            case JOKER:
                return new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9};
            case ESPION:
                return new int[] {7};
            case PORTE_BOUCLIER:
                return new int[] {1, 2, 3};
            default:
                return new int[] {4, 5, 6};
        }
    }

    static int[] couleursRef(Carte c) {
        if (c instanceof CarteClan) {
            return new int[] {((CarteClan) c).getCouleur().ordinal()};
        }
        if (((TroupeElite) c).estConfiguree()) {
            return new int[] {((TroupeElite) c).getCouleur().ordinal()};
        }
        int[] t = new int[Couleur.values().length];
        for (int i = 0; i < t.length; i++) {
            t[i] = i;
        }
        return t;
    }

    /**
     * Fait comme le joueur humain de la console : choisit la couleur et la
     * valeur des troupes d'élite non configurées, la meilleure ou au hasard.
     * Retourne les troupes configurées.
     */
    static List<TroupeElite> configurerTroupes(List<Carte> cartes, boolean colin, boolean auHasard) {
        int n = cartes.size();
        int[] col = new int[n];
        int[] val = new int[n];
        int[][] meilleur = {null, null};
        int[] rang = {-1};
        chercherAffectation(cartes, 0, col, val, colin, rang, meilleur);
        List<TroupeElite> configurees = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (cartes.get(i) instanceof TroupeElite && !((TroupeElite) cartes.get(i)).estConfiguree()) {
                TroupeElite t = (TroupeElite) cartes.get(i);
                int[] vs = valeursPossiblesRef(t);
                t.choisirCouleur(Couleur.values()[auHasard ? rnd.nextInt(6) : meilleur[0][i]]);
                t.choisirValeur(auHasard ? vs[rnd.nextInt(vs.length)] : meilleur[1][i]);
                configurees.add(t);
            }
        }
        return configurees;
    }

    static void chercherAffectation(List<Carte> cartes, int i, int[] col, int[] val, boolean colin,
            int[] rang, int[][] meilleur) {
        if (i == cartes.size()) {
            int r = rangAffectation(col, val, colin);
            if (r > rang[0]) {
                rang[0] = r;
                meilleur[0] = col.clone();
                meilleur[1] = val.clone();
            }
            return;
        }
        for (int c : couleursRef(cartes.get(i))) {
            for (int v : valeursRef(cartes.get(i))) {
                col[i] = c;
                val[i] = v;
                chercherAffectation(cartes, i + 1, col, val, colin, rang, meilleur);
            }
        }
    }

    /** Rang = 100 * type (4 = suite couleur ... 0 = somme) + somme. */
    static int rangRef(List<Carte> cartes, boolean colin) {
        int n = cartes.size();
        return meilleurRang(cartes, 0, new int[n], new int[n], colin);
    }

    static int meilleurRang(List<Carte> cartes, int i, int[] col, int[] val, boolean colin) {
        if (i == cartes.size()) {
            return rangAffectation(col, val, colin);
        }
        int best = -1;
        for (int c : couleursRef(cartes.get(i))) {
            for (int v : valeursRef(cartes.get(i))) {
                col[i] = c;
                val[i] = v;
                best = Math.max(best, meilleurRang(cartes, i + 1, col, val, colin));
            }
        }
        return best;
    }

    static int rangAffectation(int[] col, int[] val, boolean colin) {
        int somme = 0;
        for (int v : val) {
            somme += v;
        }
        if (colin) {
            return somme;
        }
        boolean memeCouleur = true;
        boolean memeValeur = true;
        for (int k = 1; k < col.length; k++) {
            memeCouleur &= col[k] == col[0];
            memeValeur &= val[k] == val[0];
        }
        int[] t = val.clone();
        Arrays.sort(t);
        boolean suite = true;
        for (int k = 1; k < t.length; k++) {
            suite &= t[k] == t[0] + k;
        }
        int type = (memeCouleur && suite) ? 4 : memeValeur ? 3 : memeCouleur ? 2 : suite ? 1 : 0;
        return type * 100 + somme;
    }

    static int rangMoteur(Combinaison c) {
        return (TypeCombinaison.values().length - 1 - c.getType().ordinal()) * 100 + c.getSomme();
    }

    static boolean estJokerRef(Carte c) {
        return c instanceof TroupeElite && ((TroupeElite) c).getType() == TypeTroupeElite.JOKER;
    }

    static boolean contientJokerRef(List<Carte> l) {
        for (Carte c : l) {
            if (estJokerRef(c)) {
                return true;
            }
        }
        return false;
    }

    static long binom(int n, int k) {
        if (k < 0 || k > n) {
            return 0;
        }
        long r = 1;
        for (int i = 1; i <= k; i++) {
            r = r * (n - k + i) / i;
        }
        return r;
    }

    /** true / false, ou null si la recherche exhaustive serait trop longue. */
    static Boolean peutBattreRef(int cible, List<Carte> adv, List<Carte> dispo,
            boolean colin, int cap) {
        List<Carte> candidats = new ArrayList<>();
        boolean jokerDeja = contientJokerRef(adv);
        for (Carte c : dispo) {
            if ((c instanceof CarteClan || c instanceof TroupeElite) && !adv.contains(c)
                    && !(jokerDeja && estJokerRef(c))) {
                candidats.add(c);
            }
        }
        int k = cap - adv.size();
        if (binom(candidats.size(), k) > BUDGET_REFERENCE) {
            return null;
        }
        return chercherRef(cible, new ArrayList<>(adv), candidats, 0, k, colin);
    }

    static boolean chercherRef(int cible, List<Carte> sim, List<Carte> cand, int debut,
            int reste, boolean colin) {
        if (reste == 0) {
            return rangRef(sim, colin) > cible;
        }
        for (int i = debut; i <= cand.size() - reste; i++) {
            Carte c = cand.get(i);
            if (estJokerRef(c) && contientJokerRef(sim)) {
                continue;
            }
            sim.add(c);
            boolean ok = chercherRef(cible, sim, cand, i + 1, reste - 1, colin);
            sim.remove(sim.size() - 1);
            if (ok) {
                return true;
            }
        }
        return false;
    }

    static List<Carte> paquetComplet(boolean avecTroupes) {
        List<Carte> l = new ArrayList<>();
        for (Couleur c : Couleur.values()) {
            for (int v = 1; v <= 9; v++) {
                l.add(clan(c, v));
            }
        }
        if (avecTroupes) {
            l.add(new TroupeElite(nextId++, TypeTroupeElite.JOKER));
            l.add(new TroupeElite(nextId++, TypeTroupeElite.JOKER));
            l.add(new TroupeElite(nextId++, TypeTroupeElite.ESPION));
            l.add(new TroupeElite(nextId++, TypeTroupeElite.PORTE_BOUCLIER));
            l.add(new TroupeElite(nextId++, TypeTroupeElite.MERCENAIRE));
        }
        return l;
    }

    static List<Carte> tirage(List<Carte> paquet, int n) {
        List<Carte> copie = new ArrayList<>(paquet);
        List<Carte> res = new ArrayList<>();
        while (res.size() < n) {
            res.add(copie.remove(rnd.nextInt(copie.size())));
        }
        return res;
    }

    static Set<ModeCombat> modes(boolean colin, boolean boue) {
        Set<ModeCombat> m = new HashSet<>();
        if (colin) {
            m.add(ModeCombat.COLIN_MAILLARD);
        }
        if (boue) {
            m.add(ModeCombat.COMBAT_DE_BOUE);
        }
        return m;
    }

    static void testEvaluateurDifferentiel(int n) {
        EvaluateurCombinaison ev = new EvaluateurCombinaison();
        List<Carte> paquet = paquetComplet(true);
        for (int i = 0; i < n; i++) {
            boolean colin = rnd.nextInt(3) == 0;
            boolean boue = rnd.nextBoolean();
            int taille = boue ? 4 : 3;
            List<Carte> a = tirage(paquet, taille);
            // au plus un Joker par côté, comme en jeu
            int nbJokers = 0;
            for (Carte c : a) {
                if (estJokerRef(c)) {
                    nbJokers++;
                }
            }
            if (nbJokers > 1) {
                continue;
            }
            List<Carte> b = tirage(paquet, taille);
            Combinaison ca = ev.evaluer(a, modes(colin, boue));
            Combinaison cb = ev.evaluer(b, modes(colin, boue));
            int ra = rangRef(a, colin);
            int rb = rangRef(b, colin);
            check(rangMoteur(ca) == ra, "evaluateur = reference",
                    a + " colin=" + colin + " moteur=" + ca.getType() + "/" + ca.getSomme() + " ref=" + ra);
            check(Integer.signum(ev.comparer(ca, cb)) == Integer.signum(Integer.compare(ra, rb)),
                    "comparer = reference", a + " vs " + b);
            check(ev.comparer(ca, ca) == 0, "comparer reflexif");
            check(Integer.signum(ev.comparer(ca, cb)) == -Integer.signum(ev.comparer(cb, ca)),
                    "comparer antisymetrique");
        }
    }

    static void testRevendicationAnticipee(int n) {
        Joueur a = new JoueurHumain("A");
        Joueur b = new JoueurHumain("B");
        int compares = 0;
        for (int i = 0; i < n; i++) {
            List<Carte> paquet = paquetComplet(true);
            boolean colin = rnd.nextInt(3) == 0;
            boolean boue = rnd.nextInt(3) == 0;
            int cap = boue ? 4 : 3;
            Borne borne = new Borne(1 + rnd.nextInt(9));
            borne.initialiserJoueurs(a, b);
            if (colin) {
                borne.poserModeCombat(new CarteModeCombat(nextId++, ModeCombat.COLIN_MAILLARD));
            }
            if (boue) {
                borne.poserModeCombat(new CarteModeCombat(nextId++, ModeCombat.COMBAT_DE_BOUE));
            }
            List<Carte> melange = tirage(paquet, paquet.size());
            List<Carte> mes = new ArrayList<>();
            List<Carte> siennes = new ArrayList<>();
            int nbSiennes = rnd.nextInt(cap);
            for (Carte c : melange) {
                if (mes.size() < cap && (!estJokerRef(c) || !contientJokerRef(mes))) {
                    mes.add(c);
                } else if (siennes.size() < nbSiennes && (!estJokerRef(c) || !contientJokerRef(siennes))) {
                    siennes.add(c);
                }
            }
            melange.removeAll(mes);
            melange.removeAll(siennes);
            for (Carte c : mes) {
                borne.poser(c, a);
            }
            for (Carte c : siennes) {
                borne.poser(c, b);
            }
            // cartes inconnues : un petit sous-ensemble du reste
            List<Carte> inconnues = tirage(melange, Math.min(melange.size(), 6 + rnd.nextInt(10)));
            Boolean ref = peutBattreRef(rangRef(mes, colin), siennes, inconnues, colin, cap);
            if (ref == null) {
                continue;
            }
            compares++;
            check(borne.peutRevendiquer(a, inconnues) == !ref, "revendication anticipee = recherche exhaustive",
                    "A=" + mes + " B=" + siennes + " inconnues=" + inconnues + " colin=" + colin + " boue=" + boue);
        }
        stats.put("revendications anticipees comparees (bornes isolees)", compares);
    }

    /** Ce que le test suit lui-même, indépendamment du moteur. */
    static class Suivi {
        Set<Integer> idsManche = new HashSet<>();
        Set<String> protections = new HashSet<>();
        Set<String> jokerPose = new HashSet<>();
        Set<String> ravitaille = new HashSet<>();
        Map<Integer, String> premierComplet = new HashMap<>();
        Map<Integer, String> bornesFigees = new HashMap<>();
        int score1;
        int score2;
        int passesConsecutives;
        String premierDeManche;
        ModePartie mode;
        boolean extensions;
    }

    static int capRef(Borne b) {
        return b.getModesCombat().contains(ModeCombat.COMBAT_DE_BOUE) ? 4 : 3;
    }

    static boolean surPlateau(Partie p, Borne b) {
        if (b == null) {
            return false;
        }
        for (Borne x : p.getPlateau().getBornes()) {
            if (x == b) {
                return true;
            }
        }
        return false;
    }

    static boolean accessibleRef(Partie p, Borne b, Joueur j) {
        return surPlateau(p, b) && !b.estRevendiquee() && b.getCartes(j).size() < capRef(b);
    }

    static boolean protegeRef(Suivi s, Borne b, Joueur j) {
        return s.protections.contains(b.getNumero() + ":" + j.getNom());
    }

    static boolean passeRef(Partie p, Joueur j) {
        boolean aClan = false;
        for (Carte c : j.getMain()) {
            aClan |= c instanceof CarteClan;
        }
        if (!aClan) {
            return true;
        }
        for (Borne b : p.getPlateau().getBornes()) {
            if (accessibleRef(p, b, j)) {
                return false;
            }
        }
        return true;
    }

    /** Règles du jeu réécrites indépendamment : l'action est-elle légale ? */
    static boolean legaleRef(Partie p, Suivi s, ActionJeu a) {
        Joueur j = p.getJoueurCourant();
        Joueur adv = p.getAdversaire(j);
        switch (a.getType()) {
            case PASSER:
                return passeRef(p, j);
            case POSER_CARTE:
                return a.getCarte() instanceof CarteClan && j.getMain().contains(a.getCarte())
                        && accessibleRef(p, a.getBorne(), j);
            default:
                break;
        }
        Carte c = a.getCarte();
        if (!(c instanceof CarteTactique) || !j.getMain().contains(c)
                || s.mode != ModePartie.TACTIQUE
                || j.getNbTactiquesJouees() > adv.getNbTactiquesJouees()) {
            return false;
        }
        Borne b = a.getBorne();
        if (c instanceof TroupeElite) {
            return accessibleRef(p, b, j) && !(estJokerRef(c) && s.jokerPose.contains(j.getNom()));
        }
        if (c instanceof CarteModeCombat) {
            return surPlateau(p, b) && !b.estRevendiquee()
                    && !b.getModesCombat().contains(((CarteModeCombat) c).getType());
        }
        if (c instanceof CarteRempart) {
            return surPlateau(p, b) && !b.estRevendiquee() && !protegeRef(s, b, j);
        }
        CarteRuse r = (CarteRuse) c;
        Carte cible = a.getCarteCible();
        Borne dest = a.getBorneDestination();
        switch (r.getType()) {
            case CHASSEUR_DE_TETE: {
                List<TypePioche> src = a.getSourcesPioche();
                if (src.size() != 3 || src.contains(null)) {
                    return false;
                }
                int pc = 0;
                for (TypePioche t : src) {
                    pc += t == TypePioche.CLAN ? 1 : 0;
                }
                return pc <= p.getPiocheClan().getNombreCartes()
                        && 3 - pc <= p.getPiocheTactique().getNombreCartes();
            }
            case RAVITAILLEMENT:
                return !p.getPiocheClan().estVide();
            case STRATEGE:
                return surPlateau(p, b) && !b.estRevendiquee() && cible != null
                        && b.getCartes(j).contains(cible)
                        && (dest == null || (dest != b && accessibleRef(p, dest, j)));
            case BANSHEE:
                return surPlateau(p, b) && !b.estRevendiquee() && !protegeRef(s, b, adv)
                        && cible != null && b.getCartes(adv).contains(cible);
            case TRAITRE:
                return surPlateau(p, b) && !b.estRevendiquee() && !protegeRef(s, b, adv)
                        && cible instanceof CarteClan && b.getCartes(adv).contains(cible)
                        && accessibleRef(p, dest, j);
            default:
                return false;
        }
    }

    static List<TypePioche> sourcesAleatoires(int n, boolean avecNull) {
        List<TypePioche> l = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(avecNull ? 3 : 2);
            l.add(x == 0 ? TypePioche.CLAN : x == 1 ? TypePioche.TACTIQUE : null);
        }
        return l;
    }

    /** Toutes les actions candidates, filtrées par l'oracle. */
    static List<ActionJeu> actionsLegalesRef(Partie p, Suivi s) {
        Joueur j = p.getJoueurCourant();
        Joueur adv = p.getAdversaire(j);
        List<Borne> bornes = p.getPlateau().getBornes();
        List<ActionJeu> cand = new ArrayList<>();
        cand.add(ActionJeu.passer());
        for (Carte c : j.getMain()) {
            if (c instanceof CarteClan) {
                for (Borne b : bornes) {
                    cand.add(ActionJeu.jouer(TypeAction.POSER_CARTE, c, b));
                }
                continue;
            }
            List<Borne> cibles = new ArrayList<>(bornes);
            cibles.add(null);
            for (Borne b : cibles) {
                ActionJeu base = ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, c, b);
                if (!(c instanceof CarteRuse)) {
                    cand.add(base);
                    continue;
                }
                switch (((CarteRuse) c).getType()) {
                    case CHASSEUR_DE_TETE:
                        if (b == null) {
                            cand.add(base.avecSourcesPioche(sourcesAleatoires(3, false)));
                            for (int nbClan = 0; nbClan <= 3; nbClan++) {
                                List<TypePioche> src = new ArrayList<>();
                                for (int k = 0; k < 3; k++) {
                                    src.add(k < nbClan ? TypePioche.CLAN : TypePioche.TACTIQUE);
                                }
                                cand.add(base.avecSourcesPioche(src));
                            }
                        }
                        break;
                    case RAVITAILLEMENT:
                        if (b == null) {
                            cand.add(base);
                        }
                        break;
                    case STRATEGE:
                        if (b != null) {
                            for (Carte x : b.getCartes(j)) {
                                for (Borne d : cibles) {
                                    cand.add(base.avecCible(x, d));
                                }
                            }
                        }
                        break;
                    case BANSHEE:
                        if (b != null) {
                            for (Carte x : b.getCartes(adv)) {
                                cand.add(base.avecCible(x, null));
                            }
                        }
                        break;
                    case TRAITRE:
                        if (b != null) {
                            for (Carte x : b.getCartes(adv)) {
                                for (Borne d : bornes) {
                                    cand.add(base.avecCible(x, d));
                                }
                            }
                        }
                        break;
                    default:
                        break;
                }
            }
        }
        List<ActionJeu> legales = new ArrayList<>();
        for (ActionJeu a : cand) {
            if (legaleRef(p, s, a)) {
                legales.add(a);
            }
        }
        return legales;
    }

    /** Coup tiré au hasard, souvent illégal. */
    static ActionJeu actionAleatoire(Partie p) {
        Joueur j = p.getJoueurCourant();
        List<Carte> pool = new ArrayList<>(j.getMain());
        if (rnd.nextInt(4) == 0) {
            pool.addAll(p.getAdversaire(j).getMain());
            pool.addAll(p.getDefausse());
            for (Borne b : p.getPlateau().getBornes()) {
                pool.addAll(b.getCartes(j));
            }
        }
        List<Borne> bornes = new ArrayList<>(p.getPlateau().getBornes());
        bornes.add(null);
        if (rnd.nextInt(10) == 0) {
            bornes.add(new Borne(5));
        }
        List<Carte> cibles = new ArrayList<>();
        for (Borne b : p.getPlateau().getBornes()) {
            for (Joueur x : joueurs(p)) {
                cibles.addAll(b.getCartes(x));
            }
        }
        cibles.addAll(j.getMain());
        cibles.add(null);
        int t = rnd.nextInt(7);
        if (t == 0) {
            return ActionJeu.passer();
        }
        Carte c = hasard(pool);
        Borne b = hasard(bornes);
        TypeAction type = t <= 3 ? TypeAction.POSER_CARTE : TypeAction.JOUER_TACTIQUE;
        if (c == null || (type == TypeAction.POSER_CARTE && b == null)) {
            return ActionJeu.passer();
        }
        ActionJeu a = ActionJeu.jouer(type, c, b);
        if (rnd.nextBoolean()) {
            a = a.avecCible(hasard(cibles), hasard(bornes));
        }
        if (rnd.nextInt(3) == 0) {
            a = a.avecSourcesPioche(sourcesAleatoires(rnd.nextInt(5), true));
        }
        return a;
    }

    static String signatureBorne(Partie p, Borne b) {
        StringBuilder sb = new StringBuilder();
        sb.append(b.getNumero()).append(b.getProprietaire() == null ? "-" : b.getProprietaire().getNom());
        for (Joueur j : joueurs(p)) {
            sb.append(ids(b.getCartes(j))).append(b.estProtegee(j) ? 'P' : '.');
        }
        sb.append(ids(b.getCartesModeCombat())).append(b.getCapaciteParCote());
        sb.append(b.getPremierJoueurComplet() == null ? "-" : b.getPremierJoueurComplet().getNom());
        return sb.toString();
    }

    static String signature(Partie p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getEtat()).append(p.isMancheTerminee()).append(p.getMancheCourante())
                .append(p.getJoueurCourant().getNom()).append(p.getNbRemisesEnAttente());
        for (Joueur j : joueurs(p)) {
            sb.append('|').append(ids(j.getMain())).append(j.getNbTactiquesJouees())
                    .append('/').append(p.getScore(j));
        }
        sb.append('|').append(ids(p.getPiocheClan().getCartes()));
        if (p.getPiocheTactique() != null) {
            sb.append('|').append(ids(p.getPiocheTactique().getCartes()));
        }
        sb.append('|').append(ids(p.getDefausse()));
        for (Borne b : p.getPlateau().getBornes()) {
            sb.append('|').append(signatureBorne(p, b));
        }
        return sb.toString();
    }

    static List<Carte> toutesLesCartes(Partie p) {
        List<Carte> toutes = new ArrayList<>();
        for (Joueur j : joueurs(p)) {
            toutes.addAll(j.getMain());
        }
        toutes.addAll(p.getPiocheClan().getCartes());
        if (p.getPiocheTactique() != null) {
            toutes.addAll(p.getPiocheTactique().getCartes());
        }
        toutes.addAll(p.getDefausse());
        for (Borne b : p.getPlateau().getBornes()) {
            for (Joueur j : joueurs(p)) {
                toutes.addAll(b.getCartes(j));
            }
            toutes.addAll(b.getCartesModeCombat());
        }
        return toutes;
    }

    static void actualiserPremierComplet(Partie p, Suivi s) {
        Joueur j1 = p.getJoueur1();
        Joueur j2 = p.getJoueur2();
        for (Borne b : p.getPlateau().getBornes()) {
            if (b.estRevendiquee()) {
                continue;
            }
            int cap = capRef(b);
            String t = s.premierComplet.get(b.getNumero());
            if (t != null) {
                Joueur jt = t.equals(j1.getNom()) ? j1 : j2;
                if (b.getCartes(jt).size() != cap) {
                    t = null;
                }
            }
            if (t == null) {
                boolean c1 = b.getCartes(j1).size() == cap;
                boolean c2 = b.getCartes(j2).size() == cap;
                check(!(c1 && c2), "ordre de completion ambigu", signatureBorne(p, b));
                t = c1 ? j1.getNom() : c2 ? j2.getNom() : null;
            }
            s.premierComplet.put(b.getNumero(), t);
            Joueur moteur = b.getPremierJoueurComplet();
            check(t == null ? moteur == null : moteur != null && t.equals(moteur.getNom()),
                    "premier joueur a completer la borne", signatureBorne(p, b) + " attendu " + t);
        }
    }

    static void verifierInvariants(Partie p, Suivi s, String ctx) {
        List<Carte> toutes = toutesLesCartes(p);
        int attendu = 54 + (s.mode == ModePartie.TACTIQUE ? 10 : 0) + (s.extensions ? 3 : 0);
        check(toutes.size() == attendu, "conservation du nombre de cartes",
                ctx + " : " + toutes.size() + " au lieu de " + attendu);
        Set<Integer> ids = new HashSet<>();
        for (Carte c : toutes) {
            ids.add(c.getId());
        }
        check(ids.size() == toutes.size(), "aucune carte en double", ctx);
        check(ids.equals(s.idsManche), "memes cartes qu'au debut de la manche", ctx);

        Joueur j1 = p.getJoueur1();
        Joueur j2 = p.getJoueur2();
        for (Carte c : p.getPiocheClan().getCartes()) {
            check(c instanceof CarteClan, "pioche Clan : uniquement des cartes Clan");
        }
        if (p.getPiocheTactique() != null) {
            for (Carte c : p.getPiocheTactique().getCartes()) {
                check(c instanceof CarteTactique, "pioche Tactique : uniquement des cartes Tactique");
            }
        }
        for (Carte c : p.getDefausse()) {
            check(!(c instanceof CarteModeCombat), "un mode de combat ne part pas a la defausse");
        }
        for (Borne b : p.getPlateau().getBornes()) {
            int cap = capRef(b);
            check(b.getCapaciteParCote() == cap, "capacite coherente avec le Combat de boue");
            Set<ModeCombat> vus = new HashSet<>();
            for (CarteModeCombat m : b.getCartesModeCombat()) {
                check(vus.add(m.getType()), "un mode de combat au plus une fois par borne");
            }
            for (Joueur j : joueurs(p)) {
                check(b.getCartes(j).size() <= cap, "cote d'une borne au plus plein", ctx);
                for (Carte c : b.getCartes(j)) {
                    check(c instanceof CarteClan || c instanceof TroupeElite,
                            "seules des troupes sont posees devant une borne");
                }
                check(b.estProtegee(j) == protegeRef(s, b, j), "protection Rempart",
                        signatureBorne(p, b));
            }
            String figee = s.bornesFigees.get(b.getNumero());
            if (figee != null) {
                check(figee.equals(signatureBorne(p, b)), "borne revendiquee figee", ctx);
            } else {
                check(!b.estRevendiquee(), "revendication non suivie par le test");
            }
        }
        for (Joueur j : joueurs(p)) {
            int jokers = 0;
            for (Borne b : p.getPlateau().getBornes()) {
                for (Carte c : b.getCartes(j)) {
                    if (estJokerRef(c)) {
                        jokers++;
                    }
                }
            }
            check(jokers <= 1, "un seul Joker par joueur sur le plateau", ctx);
        }
        check(Math.abs(j1.getNbTactiquesJouees() - j2.getNbTactiquesJouees()) <= 1,
                "au plus une carte Tactique d'ecart", ctx);
        check(p.getScore(j1) == s.score1 && p.getScore(j2) == s.score2, "scores", ctx);
    }

    static List<Carte> inconnuesRef(Partie p, Suivi s, Joueur adversaire) {
        List<Carte> l = new ArrayList<>(p.getPiocheClan().getCartes());
        if (p.getPiocheTactique() != null) {
            l.addAll(p.getPiocheTactique().getCartes());
        }
        for (Joueur j : joueurs(p)) {
            l.addAll(j.getMain());
        }
        if (s.jokerPose.contains(adversaire.getNom())) {
            List<Carte> sans = new ArrayList<>();
            for (Carte c : l) {
                if (!estJokerRef(c)) {
                    sans.add(c);
                }
            }
            return sans;
        }
        return l;
    }

    /** true / false, ou null si la vérification exhaustive est trop coûteuse. */
    static Boolean revendicableRef(Partie p, Suivi s, Borne b, Joueur j) {
        if (b.estRevendiquee()) {
            return false;
        }
        Joueur adv = p.getAdversaire(j);
        int cap = capRef(b);
        List<Carte> mes = b.getCartes(j);
        List<Carte> siennes = b.getCartes(adv);
        if (mes.size() != cap) {
            return false;
        }
        boolean colin = b.getModesCombat().contains(ModeCombat.COLIN_MAILLARD);
        int moi = rangRef(mes, colin);
        if (siennes.size() == cap) {
            int lui = rangRef(siennes, colin);
            return moi > lui || (moi == lui && j.getNom().equals(s.premierComplet.get(b.getNumero())));
        }
        Boolean bat = peutBattreRef(moi, siennes, inconnuesRef(p, s, adv), colin, cap);
        return bat == null ? null : !bat;
    }

    static int compterRef(Partie p, Joueur j) {
        int n = 0;
        for (Borne b : p.getPlateau().getBornes()) {
            if (b.getProprietaire() == j) {
                n++;
            }
        }
        return n;
    }

    static boolean gagneRef(Partie p, Joueur j) {
        if (compterRef(p, j) >= 5) {
            return true;
        }
        for (int i = 1; i <= 7; i++) {
            if (p.getPlateau().getBorne(i).getProprietaire() == j
                    && p.getPlateau().getBorne(i + 1).getProprietaire() == j
                    && p.getPlateau().getBorne(i + 2).getProprietaire() == j) {
                return true;
            }
        }
        return false;
    }

    static void debutManche(Partie p, Suivi s) {
        s.idsManche.clear();
        for (Carte c : toutesLesCartes(p)) {
            s.idsManche.add(c.getId());
        }
        s.protections.clear();
        s.jokerPose.clear();
        s.ravitaille.clear();
        s.premierComplet.clear();
        s.bornesFigees.clear();
        s.passesConsecutives = 0;
        s.premierDeManche = p.getJoueurCourant().getNom();
        int taille = s.mode == ModePartie.TACTIQUE ? 7 : 6;
        for (Joueur j : joueurs(p)) {
            check(j.getMain().size() == taille, "main de depart complete");
            check(j.getNbTactiquesJouees() == 0, "compteur Tactique remis a zero");
            for (Carte c : j.getMain()) {
                check(c instanceof CarteClan, "main de depart : uniquement des cartes Clan");
            }
        }
        check(p.getPiocheClan().getNombreCartes() == 54 - 2 * taille, "pioche Clan de depart");
        check(p.getDefausse().isEmpty(), "defausse vide en debut de manche");
        check(p.getTailleMain() == taille, "taille de main selon le mode");
    }

    /** Vérifie la fin de manche ; retourne false si la partie est finie. */
    static boolean finManche(Partie p, Suivi s, boolean parBlocage) throws Exception {
        Joueur j1 = p.getJoueur1();
        Joueur j2 = p.getJoueur2();
        int n1 = compterRef(p, j1);
        int n2 = compterRef(p, j2);
        Joueur attendu;
        if (gagneRef(p, j1)) {
            attendu = j1;
        } else if (gagneRef(p, j2)) {
            attendu = j2;
        } else {
            check(parBlocage, "fin de manche sans vainqueur ni blocage");
            attendu = n1 > n2 ? j1 : n2 > n1 ? j2 : null;
        }
        check(p.getGagnantManche() == attendu, "vainqueur de la manche");
        if (attendu == j1) {
            s.score1 += 5;
            s.score2 += n2;
        } else if (attendu == j2) {
            s.score2 += 5;
            s.score1 += n1;
        } else {
            s.score1 += n1;
            s.score2 += n2;
        }
        check(p.getScore(j1) == s.score1 && p.getScore(j2) == s.score2, "score de fin de manche",
                p.getScore(j1) + "/" + p.getScore(j2) + " attendu " + s.score1 + "/" + s.score2);

        final Partie fp = p;
        refuse(p, "jouer apres la fin de manche", () -> fp.jouerAction(ActionJeu.passer()));
        refuse(p, "piocher apres la fin de manche", () -> fp.piocher(TypePioche.CLAN));
        refuse(p, "revendiquer apres la fin de manche",
                () -> fp.revendiquerBorne(fp.getPlateau().getBorne(1)));
        refuse(p, "changer de joueur apres la fin de manche", () -> fp.changerJoueur());

        if (p.getMancheCourante() >= p.getNbManches()) {
            check(p.getEtat() == EtatPartie.TERMINEE, "partie terminee apres la derniere manche");
            Joueur g = s.score1 > s.score2 ? j1 : s.score2 > s.score1 ? j2 : null;
            check(p.getGagnantPartie() == g, "vainqueur de la partie");
            refuse(p, "nouvelle manche apres la derniere", () -> fp.nouvelleManche());
            stat("parties terminees");
            return false;
        }
        check(p.getEtat() == EtatPartie.EN_COURS, "partie toujours en cours entre deux manches");
        check(p.getGagnantPartie() == null, "pas de vainqueur avant la fin");
        String premierPrecedent = s.premierDeManche;
        p.nouvelleManche();
        check(!p.getJoueurCourant().getNom().equals(premierPrecedent),
                "le premier joueur alterne d'une manche a l'autre");
        check(p.getPlateau().getBornes().size() == 9, "nouveau plateau");
        for (Borne b : p.getPlateau().getBornes()) {
            check(!b.estRevendiquee() && b.getCartes(j1).isEmpty() && b.getCartes(j2).isEmpty()
                    && b.getCartesModeCombat().isEmpty(), "plateau vide en debut de manche");
        }
        debutManche(p, s);
        stat("manches enchainees");
        return true;
    }

    static Partie sauvegarderRecharger(Partie p) throws Exception {
        GestionnaireJeu g = GestionnaireJeu.getInstance();
        check(g.getPartieCourante() == p, "la partie jouee est la partie courante du gestionnaire");
        File f = File.createTempFile("schotten", ".ser");
        f.deleteOnExit();
        String avant = signature(p);
        g.sauvegarderPartie(f.getPath());
        Partie q = g.chargerPartie(f.getPath());
        f.delete();
        check(q != p && avant.equals(signature(q)), "sauvegarde puis chargement identiques");
        check(g.getPartieCourante() == q, "partie chargee devenue courante");
        stat("sauvegardes/chargements");
        return q;
    }

    static ActionJeu choisirAction(Partie p, List<ActionJeu> legales, boolean bots, Suivi s) {
        Joueur j = p.getJoueurCourant();
        if (bots && j instanceof JoueurVirtuel && rnd.nextInt(10) < 7) {
            ActionJeu a = ((JoueurVirtuel) j).choisirAction(p);
            check(a != null && legaleRef(p, s, a), "le bot propose un coup legal", String.valueOf(a));
            if (a != null && legaleRef(p, s, a)) {
                stat("coups de bots");
                return a;
            }
        }
        // privilégier un peu les cartes Tactique pour bien les tester
        List<ActionJeu> tactiques = new ArrayList<>();
        for (ActionJeu a : legales) {
            if (a.getType() == TypeAction.JOUER_TACTIQUE) {
                tactiques.add(a);
            }
        }
        if (!tactiques.isEmpty() && rnd.nextInt(3) == 0) {
            return hasard(tactiques);
        }
        return hasard(legales);
    }

    static String nomAction(ActionJeu a) {
        if (a.getType() != TypeAction.JOUER_TACTIQUE) {
            return a.getType().toString();
        }
        Carte c = a.getCarte();
        if (c instanceof CarteRuse) {
            return "ruse " + ((CarteRuse) c).getType();
        }
        if (c instanceof TroupeElite) {
            return "troupe " + ((TroupeElite) c).getType();
        }
        if (c instanceof CarteModeCombat) {
            return "mode " + ((CarteModeCombat) c).getType();
        }
        return "rempart";
    }

    static void verifierEffet(Partie p, Suivi s, ActionJeu a, Joueur j, int mainAvant,
            int clanAvant, int tactAvant, int tactJoueesAvant, int defausseAvant) {
        Carte c = a.getCarte();
        Joueur adv = p.getAdversaire(j);
        String n = nomAction(a);
        if (a.getType() == TypeAction.PASSER) {
            check(j.getMain().size() == mainAvant, "passer ne change pas la main");
            return;
        }
        check(!j.getMain().contains(c), "carte jouee sortie de la main : " + n);
        if (a.getType() == TypeAction.POSER_CARTE) {
            check(a.getBorne().getCartes(j).contains(c), "carte Clan posee sur la borne");
            return;
        }
        check(j.getNbTactiquesJouees() == tactJoueesAvant + 1, "compteur Tactique incremente : " + n);
        if (c instanceof TroupeElite) {
            check(a.getBorne().getCartes(j).contains(c), "troupe posee sur la borne");
        } else if (c instanceof CarteModeCombat) {
            check(a.getBorne().getCartesModeCombat().contains(c), "mode de combat pose sur la borne");
        } else {
            check(!p.getDefausse().isEmpty() && p.getDefausse().get(p.getDefausse().size() - 1) == c,
                    "carte jouee placee dans la defausse : " + n);
        }
        if (!(c instanceof CarteRuse)) {
            return;
        }
        Carte cible = a.getCarteCible();
        Borne dest = a.getBorneDestination();
        switch (((CarteRuse) c).getType()) {
            case CHASSEUR_DE_TETE: {
                int pc = 0;
                int pt = 0;
                for (TypePioche t : a.getSourcesPioche()) {
                    if (t == TypePioche.CLAN) {
                        pc++;
                    } else {
                        pt++;
                    }
                }
                check(p.getPiocheClan().getNombreCartes() == clanAvant - pc
                        && p.getPiocheTactique().getNombreCartes() == tactAvant - pt,
                        "Chasseur : cartes tirees dans les pioches choisies");
                check(j.getMain().size() == mainAvant - 1 + 3, "Chasseur : 3 cartes piochees");
                check(p.getNbRemisesEnAttente() == 2, "Chasseur : 2 cartes a remettre");
                break;
            }
            case RAVITAILLEMENT: {
                int tirees = Math.min(2, clanAvant);
                check(p.getPiocheClan().getNombreCartes() == clanAvant - tirees, "Ravitaillement : 2 cartes Clan");
                check(j.getMain().size() == mainAvant - 1 + tirees, "Ravitaillement : main apres pioche");
                check(p.getNbRemisesEnAttente() == 0,
                        "Ravitaillement : rien a remettre (la carte autorise a depasser la limite)");
                break;
            }
            case STRATEGE:
                check(!a.getBorne().getCartes(j).contains(cible), "Strategie : carte retiree de la borne");
                if (dest == null) {
                    check(p.getDefausse().contains(cible), "Stratege : carte defaussee");
                } else {
                    check(dest.getCartes(j).contains(cible), "Stratege : carte deplacee");
                }
                break;
            case BANSHEE:
                check(!a.getBorne().getCartes(adv).contains(cible) && p.getDefausse().contains(cible),
                        "Banshee : carte adverse defaussee");
                break;
            case TRAITRE:
                check(!a.getBorne().getCartes(adv).contains(cible) && dest.getCartes(j).contains(cible),
                        "Traitre : carte adverse passee de notre cote");
                break;
            default:
                break;
        }
    }

    static void comparerAidesMoteur(Partie p, Suivi s, List<ActionJeu> legales) {
        Joueur j = p.getJoueurCourant();
        check(p.peutPasser(j) == passeRef(p, j), "peutPasser = oracle");
        for (Carte c : j.getMain()) {
            Set<Borne> ref = new HashSet<>();
            boolean jouable = false;
            for (ActionJeu a : legales) {
                if (a.getCarte() == c) {
                    jouable = true;
                    if (a.getBorne() != null) {
                        ref.add(a.getBorne());
                    }
                }
            }
            check(p.peutJouer(j, c) == jouable, "peutJouer = oracle", c + " " + jouable);
            boolean sansBorne = c instanceof CarteRuse
                    && (((CarteRuse) c).getType() == TypeRuse.CHASSEUR_DE_TETE
                    || ((CarteRuse) c).getType() == TypeRuse.RAVITAILLEMENT);
            if (!sansBorne) {
                check(ref.equals(new HashSet<>(p.getBornesCibles(j, c))), "getBornesCibles = oracle",
                        c + " moteur=" + p.getBornesCibles(j, c).size() + " ref=" + ref.size());
            }
        }
    }

    static JoueurVirtuel bot(String nom) {
        int k = rnd.nextInt(3);
        if (k == 2) {
            stat("bots adaptatifs");
            return new JoueurVirtuel(nom, new StrategieSimple(), true);
        }
        return new JoueurVirtuel(nom, k == 0 ? new StrategieSimple() : new StrategieDefensive());
    }

    static Partie jouerPartieAleatoire(ModePartie mode, boolean ext, int manches, boolean bots)
            throws Exception {
        Joueur a = bots ? bot("A") : new JoueurHumain("A");
        Joueur b = bots ? bot("B") : new JoueurHumain("B");
        Partie p = GestionnaireJeu.getInstance().creerPartie(a, b, mode, ext, manches);
        Suivi s = new Suivi();
        s.mode = mode;
        s.extensions = ext;
        debutManche(p, s);
        verifierInvariants(p, s, "depart");

        int tours = 0;
        while (true) {
            if (++tours > 2000) {
                check(false, "manche interminable (plus de 2000 tours)");
                return p;
            }
            if (rnd.nextInt(80) == 0) {
                p = sauvegarderRecharger(p);
            }
            if (rnd.nextInt(100) == 0) {
                final Partie fp = p;
                p.mettreEnPause();
                refuse(p, "jouer pendant la pause", () -> fp.jouerAction(ActionJeu.passer()));
                p.reprendre();
                check(p.getEtat() == EtatPartie.EN_COURS, "reprise apres pause");
            }
            final Partie fp = p;
            Joueur j = p.getJoueurCourant();
            String ctx = "manche " + p.getMancheCourante() + " tour " + tours;

            // Avant de jouer : revendiquer, piocher et finir le tour sont interdits.
            refuse(p, "revendiquer avant d'avoir joue",
                    () -> fp.revendiquerBorne(hasard(fp.getPlateau().getBornes())));
            refuse(p, "piocher avant d'avoir joue", () -> fp.piocher(TypePioche.CLAN));
            refuse(p, "finir son tour avant d'avoir joue", () -> fp.changerJoueur());

            List<ActionJeu> legales = actionsLegalesRef(p, s);
            check(!legales.isEmpty(), "toujours au moins un coup possible", ctx);
            comparerAidesMoteur(p, s, legales);

            // Coups illégaux : refusés sans effet.
            for (int k = 0; k < 4; k++) {
                final ActionJeu x = actionAleatoire(p);
                if (!legaleRef(p, s, x)) {
                    refuse(p, "coup illegal " + nomAction(x), () -> fp.jouerAction(x));
                    stat("coups illegaux refuses");
                }
            }

            ActionJeu action = choisirAction(p, legales, bots, s);
            int mainAvant = j.getMain().size();
            int clanAvant = p.getPiocheClan().getNombreCartes();
            int tactAvant = p.getPiocheTactique() == null ? 0 : p.getPiocheTactique().getNombreCartes();
            int tactJoueesAvant = j.getNbTactiquesJouees();
            int defausseAvant = p.getDefausse().size();
            try {
                p.jouerAction(action);
            } catch (Exception e) {
                check(false, "coup legal refuse par le moteur : " + nomAction(action), e.toString());
                return p;
            }
            stat("coup " + nomAction(action));
            if (estJokerRef(action.getCarte())) {
                s.jokerPose.add(j.getNom());
                stat("Jokers poses");
            }
            if (estJokerRef(action.getCarteCible())) {
                stat("Jokers retires du plateau (Banshee, Stratege)");
            }
            if (action.getCarte() instanceof CarteRuse
                    && ((CarteRuse) action.getCarte()).getType() == TypeRuse.RAVITAILLEMENT) {
                s.ravitaille.add(j.getNom());
            }
            if (action.getCarte() instanceof CarteRempart) {
                s.protections.add(action.getBorne().getNumero() + ":" + j.getNom());
            }
            s.passesConsecutives = action.getType() == TypeAction.PASSER ? s.passesConsecutives + 1 : 0;
            verifierEffet(p, s, action, j, mainAvant, clanAvant, tactAvant, tactJoueesAvant, defausseAvant);
            final ActionJeu deja = action;
            refuse(p, "jouer deux fois dans le meme tour", () -> fp.jouerAction(deja));

            // Cartes à remettre sous les pioches.
            while (p.getNbRemisesEnAttente() > 0) {
                refuse(p, "piocher avant les remises", () -> fp.piocher(TypePioche.CLAN));
                refuse(p, "finir le tour avant les remises", () -> fp.changerJoueur());
                refuse(p, "revendiquer avant les remises",
                        () -> fp.revendiquerBorne(fp.getPlateau().getBorne(1)));
                refuse(p, "remettre une carte absente de la main",
                        () -> fp.remettreSousPioche(fp.getAdversaire(fp.getJoueurCourant()).getMain().isEmpty()
                                ? null : fp.getAdversaire(fp.getJoueurCourant()).getMain().get(0)));
                Carte r = hasard(j.getMain());
                if (bots && j instanceof JoueurVirtuel) {
                    r = ((JoueurVirtuel) j).choisirCarteARemettre();
                    check(j.getMain().contains(r), "le bot remet une carte de sa main");
                    stat("cartes remises par un bot");
                }
                int avant = j.getMain().size();
                p.remettreSousPioche(r);
                Pioche cible = r instanceof CarteTactique ? p.getPiocheTactique() : p.getPiocheClan();
                List<Carte> l = cible.getCartes();
                check(!j.getMain().contains(r) && j.getMain().size() == avant - 1
                        && l.get(l.size() - 1) == r, "carte remise sous la bonne pioche");
                stat("cartes remises sous la pioche");
            }
            refuse(p, "remettre une carte sans remise attendue",
                    () -> fp.remettreSousPioche(fp.getJoueurCourant().getMain().isEmpty()
                            ? null : fp.getJoueurCourant().getMain().get(0)));
            actualiserPremierComplet(p, s);
            verifierInvariants(p, s, ctx + " apres " + nomAction(action));

            // Revendications : moteur comparé à l'oracle.
            List<Borne> revendicables = p.getBornesRevendicables(j);
            for (Borne b2 : p.getPlateau().getBornes()) {
                Boolean ref = revendicableRef(p, s, b2, j);
                if (ref == null) {
                    stat("revendications non verifiees (trop couteuses)");
                    continue;
                }
                check(revendicables.contains(b2) == ref, "bornes revendicables = oracle",
                        ctx + " " + signatureBorne(p, b2) + " ref=" + ref);
                if (ref && !b2.getCartes(p.getAdversaire(j)).isEmpty()
                        && b2.getCartes(p.getAdversaire(j)).size() < capRef(b2)) {
                    stat("revendications anticipees valides");
                }
            }
            List<Borne> aRevendiquer = new ArrayList<>();
            if (bots && j instanceof JoueurVirtuel && rnd.nextBoolean()) {
                List<Borne> choix = ((JoueurVirtuel) j).choisirRevendications(p);
                check(revendicables.containsAll(choix), "le bot ne revendique que des bornes revendicables");
                aRevendiquer.addAll(choix);
            } else {
                for (Borne b2 : revendicables) {
                    if (rnd.nextInt(4) != 0) {
                        aRevendiquer.add(b2);
                    }
                }
                // Comme la console : bornes dont l'adversaire humain doit encore choisir ses troupes.
                Joueur adv = p.getAdversaire(j);
                if (j instanceof JoueurHumain && adv instanceof JoueurHumain) {
                    for (Borne b2 : p.getPlateau().getBornes()) {
                        if (!revendicables.contains(b2) && !b2.estRevendiquee() && b2.estComplete(j)
                                && b2.aTroupeNonChoisie(adv) && rnd.nextBoolean()) {
                            aRevendiquer.add(b2);
                            stat("revendications tentees avant le choix de l'adversaire");
                        }
                    }
                }
            }
            // une tentative sur une borne non revendicable
            Borne essai = hasard(p.getPlateau().getBornes());
            if (!revendicables.contains(essai)) {
                String avant = signature(p);
                boolean acceptee;
                try {
                    acceptee = p.revendiquerBorne(essai);
                } catch (CoupInvalideException e) {
                    acceptee = false;
                    check(action.getType() != TypeAction.PASSER,
                            "revendiquer apres avoir passe : exception du moteur", e.getMessage());
                }
                check(!acceptee && avant.equals(signature(p)),
                        "revendication impossible refusee sans effet");
            }
            boolean finie = false;
            for (Borne b2 : aRevendiquer) {
                if (p.isMancheTerminee()) {
                    break;
                }
                Boolean attendu = true;
                List<TroupeElite> configurees = new ArrayList<>();
                if (j instanceof JoueurHumain) {
                    boolean auHasard = rnd.nextInt(5) == 0;
                    boolean colin = b2.getModesCombat().contains(ModeCombat.COLIN_MAILLARD);
                    configurees = configurerTroupes(b2.getCartes(j), colin, auHasard);
                    if (auHasard && !configurees.isEmpty()) {
                        stat("troupes configurees au hasard avant de revendiquer");
                    }
                    Joueur adv = p.getAdversaire(j);
                    check(b2.aTroupeNonChoisie(adv) == aTroupeNonChoisieRef(b2, adv),
                            "troupe adverse a choisir = oracle", ctx);
                    if (adv instanceof JoueurHumain && b2.aTroupeNonChoisie(adv)) {
                        configurees.addAll(configurerTroupes(b2.getCartes(adv), colin, rnd.nextInt(3) == 0));
                        stat("troupes choisies par l'adversaire au moment de la revendication");
                    }
                    if (!configurees.isEmpty()) {
                        attendu = revendicableRef(p, s, b2, j);
                    }
                }
                boolean ok;
                try {
                    ok = p.revendiquerBorne(b2);
                } catch (CoupInvalideException e) {
                    ok = false;
                    check(false, "revendication refusee par une exception", ctx + " " + e.getMessage()
                            + (action.getType() == TypeAction.PASSER ? " (apres avoir passe)" : ""));
                }
                if (attendu != null) {
                    check(ok == attendu, "revendication acceptee selon la combinaison choisie", ctx);
                }
                if (!ok) {
                    stat("revendications refusees apres le choix des troupes");
                    for (TroupeElite t : configurees) {
                        check(t.estConfiguree(), "choix de troupe definitif apres un refus", ctx);
                    }
                    check(!p.getBornesRevendicables(j).contains(b2) && !b2.aTroupeNonChoisie(p.getAdversaire(j)),
                            "borne refusee : plus proposee pendant ce tour", ctx);
                    boolean reessai;
                    try {
                        reessai = p.revendiquerBorne(b2);
                    } catch (CoupInvalideException e) {
                        reessai = false;
                    }
                    check(!reessai && !b2.estRevendiquee(), "borne refusee : seconde tentative refusee", ctx);
                    continue;
                }
                check(b2.getProprietaire() == j && b2.getCartes(j).size() == capRef(b2),
                        "borne revendiquee avec une combinaison complete");
                s.bornesFigees.put(b2.getNumero(), signatureBorne(p, b2));
                s.passesConsecutives = 0;
                stat("bornes revendiquees");
                check(p.isMancheTerminee() == gagneRef(p, j),
                        "fin immediate de la manche (5 bornes ou 3 adjacentes)", ctx);
                if (p.isMancheTerminee()) {
                    finie = true;
                }
            }
            if (finie) {
                stat("manches gagnees par revendication");
                if (!finManche(p, s, false)) {
                    return p;
                }
                continue;
            }

            // Pioche.
            List<TypePioche> types = p.getTypesPiochePossibles();
            List<TypePioche> typesRef = new ArrayList<>();
            if (j.getMain().size() < p.getTailleMain()) {
                if (!p.getPiocheClan().estVide()) {
                    typesRef.add(TypePioche.CLAN);
                }
                if (p.getPiocheTactique() != null && !p.getPiocheTactique().estVide()) {
                    typesRef.add(TypePioche.TACTIQUE);
                }
            }
            check(types.equals(typesRef), "pioches possibles = oracle", ctx);
            if (types.isEmpty()) {
                refuse(p, "piocher sans pioche possible", () -> fp.piocher(TypePioche.CLAN));
                if (p.getPiocheTactique() != null && p.getPiocheTactique().estVide()) {
                    refuse(p, "piocher dans une pioche Tactique vide", () -> fp.piocher(TypePioche.TACTIQUE));
                }
            } else {
                refuse(p, "finir le tour sans piocher", () -> fp.changerJoueur());
                TypePioche t = hasard(types);
                if (bots && j instanceof JoueurVirtuel) {
                    TypePioche tb = ((JoueurVirtuel) j).choisirPioche(p);
                    check(types.contains(tb), "le bot choisit une pioche possible");
                    if (types.contains(tb)) {
                        t = tb;
                    }
                }
                Pioche pioche = t == TypePioche.CLAN ? p.getPiocheClan() : p.getPiocheTactique();
                Carte dessus = pioche.getCartes().get(0);
                Carte tiree = p.piocher(t);
                check(tiree == dessus && j.getMain().contains(tiree), "carte tiree du dessus de la pioche");
                refuse(p, "piocher deux fois", () -> fp.piocher(TypePioche.CLAN));
                refuse(p, "revendiquer apres avoir pioche",
                        () -> fp.revendiquerBorne(fp.getPlateau().getBorne(1)));
            }
            int limite = p.getTailleMain() + (s.ravitaille.contains(j.getNom()) ? 1 : 0);
            check(j.getMain().size() <= limite, "limite de cartes en main en fin de tour",
                    ctx + " main=" + j.getMain().size() + " apres " + nomAction(action));
            verifierInvariants(p, s, ctx + " apres pioche");

            p.changerJoueur();
            if (p.isMancheTerminee()) {
                check(s.passesConsecutives >= 2, "fin par blocage seulement apres deux passes", ctx);
                stat("manches finies par blocage");
                if (!finManche(p, s, true)) {
                    return p;
                }
                continue;
            }
            check(s.passesConsecutives < 2, "deux passes consecutives terminent la manche", ctx);
            check(p.getJoueurCourant() == p.getAdversaire(j), "le joueur change");
        }
    }

    static Partie partie(ModePartie m, boolean ext) {
        Partie p = new Partie(new JoueurHumain("A"), new JoueurHumain("B"), m, ext, 1);
        p.initialiser();
        return p;
    }

    static void terminerTour(Partie p) throws CoupInvalideException {
        List<TypePioche> t = p.getTypesPiochePossibles();
        if (!t.isEmpty()) {
            p.piocher(t.get(0));
        }
        p.changerJoueur();
    }

    static void viderMainsEtPioches(Partie p) {
        while (!p.getPiocheClan().estVide()) {
            p.getPiocheClan().tirer();
        }
        if (p.getPiocheTactique() != null) {
            while (!p.getPiocheTactique().estVide()) {
                p.getPiocheTactique().tirer();
            }
        }
        for (Joueur j : joueurs(p)) {
            for (Carte c : new ArrayList<>(j.getMain())) {
                j.retirerCarte(c);
            }
        }
    }

    static void cible(String nom, Action a) {
        try {
            a.run();
        } catch (Exception e) {
            check(false, "test cible " + nom + " interrompu : " + e);
        }
    }

    static void testRempart() throws Exception {
        Partie p = partie(ModePartie.TACTIQUE, true);
        Joueur a = p.getJoueurCourant();
        Joueur b = p.getAdversaire(a);
        Borne b3 = p.getPlateau().getBorne(3);
        b3.poser(clan(Couleur.ROUGE, 2), a);
        b3.poser(clan(Couleur.BLEU, 2), b);

        CarteRempart ra = new CarteRempart(nextId++);
        a.recevoirCarte(ra);
        p.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ra, b3));
        check(b3.estProtegee(a) && !b3.estProtegee(b), "Rempart : cote du joueur protege");
        check(p.getDefausse().contains(ra) && !a.getMain().contains(ra),
                "Rempart : la carte va a la defausse (avant : elle disparaissait)");
        terminerTour(p);

        CarteRempart rb = new CarteRempart(nextId++);
        b.recevoirCarte(rb);
        check(p.getBornesCibles(b, rb).contains(b3), "Rempart adverse possible sur la meme borne");
        p.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, rb, b3));
        check(b3.estProtegee(b) && b3.estProtegee(a),
                "Rempart : les deux joueurs protegent la meme borne (avant : perdu sans effet)");
        terminerTour(p);

        CarteRuse banshee = new CarteRuse(nextId++, TypeRuse.BANSHEE);
        a.recevoirCarte(banshee);
        Carte visee = b3.getCartes(b).get(0);
        final Partie fp = p;
        refuse(p, "Banshee sur un cote protege",
                () -> fp.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, banshee, b3).avecCible(visee, null)));
    }

    static void testRavitaillementLimite() throws Exception {
        Partie p = partie(ModePartie.TACTIQUE, true);
        Joueur a = p.getJoueurCourant();
        Carte sortie = a.getMain().get(0);
        a.retirerCarte(sortie);
        p.getPiocheClan().ajouterCarte(sortie);
        CarteRuse rav = new CarteRuse(nextId++, TypeRuse.RAVITAILLEMENT);
        a.recevoirCarte(rav);
        check(a.getMain().size() == 7, "Ravitaillement : main pleine au depart");
        p.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, rav, null));
        check(a.getMain().size() == 8 && p.getNbRemisesEnAttente() == 0,
                "Ravitaillement : 2 cartes piochees, main de 8 autorisee");
        check(p.getTypesPiochePossibles().isEmpty(), "Ravitaillement : pas de pioche en plus");
        p.changerJoueur();
        jouerAilleurs(p);
        terminerTour(p);
        p.jouerCarte(premiereClan(a), p.getPlateau().getBorne(2));
        check(a.getMain().size() == 7 && p.getTypesPiochePossibles().isEmpty(),
                "Ravitaillement : la main redescend a 7 sans piocher");
    }

    /** Partie tactique sans carte en main ni dans les pioches : les cartes inconnues sont maîtrisées. */
    static Partie partieVide() {
        Partie p = partie(ModePartie.TACTIQUE, false);
        viderMainsEtPioches(p);
        return p;
    }

    /** Le joueur courant reçoit la carte puis la joue. */
    static void jouer(Partie p, Carte c, Borne b) throws CoupInvalideException {
        p.getJoueurCourant().recevoirCarte(c);
        TypeAction t = c instanceof CarteClan ? TypeAction.POSER_CARTE : TypeAction.JOUER_TACTIQUE;
        p.jouerAction(ActionJeu.jouer(t, c, b));
    }

    /** Le joueur courant pose une carte Clan sur une borne qui ne sert pas au scénario. */
    static void jouerAilleurs(Partie p) throws CoupInvalideException {
        Joueur j = p.getJoueurCourant();
        for (int n : new int[] {9, 6, 4, 3}) {
            Borne b = p.getPlateau().getBorne(n);
            if (b.peutRecevoir(j)) {
                jouer(p, clan(Couleur.ORANGE, 1 + nextId % 9), b);
                return;
            }
        }
    }

    static Carte premiereClan(Joueur j) {
        for (Carte c : j.getMain()) {
            if (c instanceof CarteClan) {
                return c;
            }
        }
        return null;
    }

    static TroupeElite joker() {
        return new TroupeElite(nextId++, TypeTroupeElite.JOKER);
    }

    /** B pose un Joker, puis A essaie de revendiquer : tous les cas, en suivant les vrais tours. */
    static void testJokerScenarios() throws Exception {
        // 1. Les deux côtés complets, le Joker de B prend la meilleure valeur pour B.
        Partie p1 = partieVide();
        Joueur a = p1.getJoueurCourant();
        Joueur b = p1.getAdversaire(a);
        Borne x = p1.getPlateau().getBorne(1);
        x.poser(clan(Couleur.ROUGE, 8), b);
        x.poser(clan(Couleur.ROUGE, 9), b);
        x.poser(clan(Couleur.BLEU, 9), a);
        x.poser(clan(Couleur.VERT, 9), a);
        jouerAilleurs(p1);
        terminerTour(p1);
        jouer(p1, joker(), x);
        terminerTour(p1);
        jouer(p1, clan(Couleur.JAUNE, 9), x);
        check(!p1.revendiquerBorne(x),
                "Joker 1 : rouge 8, 9 + Joker = suite couleur, le brelan de 9 de A ne suffit pas");
        terminerTour(p1);
        p1.passer();
        configurerTroupes(x.getCartes(b), false, false);
        try {
            check(p1.revendiquerBorne(x) && x.getProprietaire() == b,
                    "Joker 1 : B revendique la borne avec sa suite couleur");
        } catch (CoupInvalideException e) {
            check(false, "Joker 1 : B ne peut plus que passer et ne peut pas revendiquer", e.getMessage());
        }

        // 2. Le Joker ne gagne pas tout : 1, 5 + Joker ne donne qu'une somme.
        Partie p2 = partieVide();
        a = p2.getJoueurCourant();
        b = p2.getAdversaire(a);
        x = p2.getPlateau().getBorne(1);
        x.poser(clan(Couleur.ROUGE, 1), b);
        x.poser(clan(Couleur.BLEU, 5), b);
        x.poser(clan(Couleur.JAUNE, 2), a);
        x.poser(clan(Couleur.VERT, 2), a);
        jouerAilleurs(p2);
        terminerTour(p2);
        jouer(p2, joker(), x);
        terminerTour(p2);
        jouer(p2, clan(Couleur.MAUVE, 2), x);
        check(p2.revendiquerBorne(x) && x.getProprietaire() == a,
                "Joker 2 : 1, 5 + Joker = somme, le brelan de 2 de A gagne");

        // 3. Revendication anticipée : B n'a que son Joker et un rouge 9.
        Partie p3 = partieVide();
        a = p3.getJoueurCourant();
        b = p3.getAdversaire(a);
        x = p3.getPlateau().getBorne(1);
        x.poser(clan(Couleur.BLEU, 8), a);
        x.poser(clan(Couleur.VERT, 8), a);
        x.poser(clan(Couleur.ROUGE, 9), b);
        jouerAilleurs(p3);
        terminerTour(p3);
        jouer(p3, joker(), x);
        terminerTour(p3);
        jouer(p3, clan(Couleur.JAUNE, 8), x);
        Carte r7 = clan(Couleur.ROUGE, 7);
        b.recevoirCarte(r7);
        check(!p3.getBornesRevendicables(a).contains(x),
                "Joker 3 : B peut encore faire rouge 7, 8 (Joker), 9 : refus");
        b.retirerCarte(r7);
        a.recevoirCarte(r7);
        check(!p3.getBornesRevendicables(a).contains(x),
                "Joker 3 : le rouge 7 dans la main de A ne sert pas de preuve : refus");
        a.retirerCarte(r7);
        b.recevoirCarte(clan(Couleur.MAUVE, 1));
        check(p3.getBornesRevendicables(a).contains(x) && p3.revendiquerBorne(x),
                "Joker 3 : avec seulement un mauve 1, B ne fait qu'une somme : revendication acceptee");

        // 4. Le Joker de B est défaussé par une Banshee : le second Joker reste en main.
        Partie p4 = partieVide();
        a = p4.getJoueurCourant();
        b = p4.getAdversaire(a);
        x = p4.getPlateau().getBorne(1);
        Borne y = p4.getPlateau().getBorne(5);
        Borne z = p4.getPlateau().getBorne(7);
        x.poser(clan(Couleur.ROUGE, 7), a);
        x.poser(clan(Couleur.BLEU, 7), a);
        x.poser(clan(Couleur.VERT, 7), a);
        x.poser(clan(Couleur.JAUNE, 8), b);
        x.poser(clan(Couleur.JAUNE, 9), b);
        // jaune 7 et Espion visibles ailleurs : seul un Joker battrait le brelan de A
        z.poser(clan(Couleur.JAUNE, 7), a);
        z.poser(new TroupeElite(nextId++, TypeTroupeElite.ESPION), a);
        jouerAilleurs(p4);
        terminerTour(p4);
        TroupeElite j1 = joker();
        jouer(p4, j1, y);
        terminerTour(p4);
        CarteRuse banshee = new CarteRuse(nextId++, TypeRuse.BANSHEE);
        a.recevoirCarte(banshee);
        p4.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, banshee, y).avecCible(j1, null));
        check(p4.getDefausse().contains(j1), "Joker 4 : la Banshee defausse le Joker de B");
        final TroupeElite j2 = joker();
        b.recevoirCarte(j2);
        check(p4.getBornesRevendicables(a).contains(x),
                "Joker 4 : B a deja pose un Joker (meme defausse), le second ne compte plus");
        terminerTour(p4);
        check(p4.peutJouerTactique(b), "Joker 4 : B a encore droit a une carte Tactique");
        check(p4.getBornesCibles(b, j2).isEmpty(),
                "Joker 4 : le second Joker reste en main jusqu'a la fin (livret)");
        final Partie fp4 = p4;
        final Borne fx = x;
        refuse(p4, "poser le second Joker apres la perte du premier",
                () -> fp4.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, j2, fx)));

        // 5. B défausse lui-même son Joker avec le Stratège : même règle.
        Partie p5 = partieVide();
        a = p5.getJoueurCourant();
        b = p5.getAdversaire(a);
        y = p5.getPlateau().getBorne(5);
        Borne w = p5.getPlateau().getBorne(8);
        jouerAilleurs(p5);
        terminerTour(p5);
        TroupeElite k1 = joker();
        jouer(p5, k1, y);
        terminerTour(p5);
        jouer(p5, new CarteModeCombat(nextId++, ModeCombat.COLIN_MAILLARD), w);
        terminerTour(p5);
        CarteRuse stratege = new CarteRuse(nextId++, TypeRuse.STRATEGE);
        b.recevoirCarte(stratege);
        p5.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, stratege, y).avecCible(k1, null));
        check(p5.getDefausse().contains(k1), "Joker 5 : le Stratege defausse le Joker de B");
        terminerTour(p5);
        jouer(p5, new CarteModeCombat(nextId++, ModeCombat.COMBAT_DE_BOUE), w);
        terminerTour(p5);
        TroupeElite k2 = joker();
        b.recevoirCarte(k2);
        check(p5.peutJouerTactique(b) && p5.getBornesCibles(b, k2).isEmpty(),
                "Joker 5 : le second Joker reste en main apres un Stratege");

        // 6. A (qui revendique) a posé un Joker : le second reste jouable par B.
        Partie p6 = partieVide();
        a = p6.getJoueurCourant();
        b = p6.getAdversaire(a);
        x = p6.getPlateau().getBorne(1);
        z = p6.getPlateau().getBorne(7);
        x.poser(clan(Couleur.ROUGE, 7), a);
        x.poser(clan(Couleur.BLEU, 7), a);
        x.poser(clan(Couleur.VERT, 7), a);
        x.poser(clan(Couleur.JAUNE, 8), b);
        x.poser(clan(Couleur.JAUNE, 9), b);
        z.poser(clan(Couleur.JAUNE, 7), a);
        z.poser(new TroupeElite(nextId++, TypeTroupeElite.ESPION), a);
        jouer(p6, joker(), p6.getPlateau().getBorne(9));
        terminerTour(p6);
        jouerAilleurs(p6);
        terminerTour(p6);
        jouerAilleurs(p6);
        TroupeElite m2 = joker();
        b.recevoirCarte(m2);
        check(!p6.getBornesRevendicables(a).contains(x),
                "Joker 6 : B n'a pas pose de Joker, le second peut encore battre A : refus");
        b.retirerCarte(m2);
        check(p6.getBornesRevendicables(a).contains(x),
                "Joker 6 : sans le second Joker, rien ne bat le brelan de A");
        a.recevoirCarte(m2);
        check(!p6.getBornesRevendicables(a).contains(x),
                "Joker 6 : le Joker dans la main de A ne sert pas de preuve : refus");
    }

    /**
     * A ne peut plus que passer (aucune carte) alors qu'il a gagné la borne 9 :
     * il doit pouvoir la revendiquer, sinon la manche finit par blocage.
     */
    static void testPasserPuisRevendiquer() throws Exception {
        Partie p = partieVide();
        Joueur a = p.getJoueurCourant();
        Joueur b = p.getAdversaire(a);
        for (int n = 1; n <= 9; n++) {
            Borne bn = p.getPlateau().getBorne(n);
            Joueur fort = (n % 2 == 1) ? a : b;
            bn.poser(clan(Couleur.ROUGE, 9), fort);
            bn.poser(clan(Couleur.BLEU, 9), fort);
            bn.poser(clan(Couleur.VERT, 9), fort);
            Joueur faible = p.getAdversaire(fort);
            bn.poser(clan(Couleur.JAUNE, 1), faible);
            bn.poser(clan(Couleur.MAUVE, 3), faible);
            bn.poser(clan(Couleur.ORANGE, 5), faible);
            if (n < 9) {
                check(bn.revendiquer(fort, new ArrayList<Carte>()), "preparation : borne " + n);
            }
        }
        Borne b9 = p.getPlateau().getBorne(9);
        p.passer();
        check(p.getBornesRevendicables(a).contains(b9),
                "passer puis revendiquer : la borne gagnee est proposee");
        try {
            p.revendiquerBorne(b9);
        } catch (CoupInvalideException e) {
            check(false, "passer puis revendiquer : refuse par le moteur (" + e.getMessage() + ")");
        }
        if (!p.isMancheTerminee()) {
            p.changerJoueur();
            p.passer();
            p.changerJoueur();
        }
        check(p.isMancheTerminee() && p.getGagnantManche() == a,
                "passer puis revendiquer : A gagne avec sa 5e borne (sinon manche nulle par blocage)");
    }

    static boolean aTroupeNonChoisieRef(Borne b, Joueur j) {
        List<Carte> cartes = b.getCartes(j);
        if (cartes.size() != capRef(b)) {
            return false;
        }
        for (Carte c : cartes) {
            if (c instanceof TroupeElite && !((TroupeElite) c).estConfiguree()) {
                return true;
            }
        }
        return false;
    }

    /**
     * X revendique une borne où le côté de Y est complet avec un Joker non choisi :
     * c'est Y qui choisit, et son choix décide du résultat.
     */
    static void testChoixAdversaire() throws Exception {
        for (boolean bonChoix : new boolean[] {false, true}) {
            Partie p = partieVide();
            Joueur x = p.getJoueurCourant();
            Joueur y = p.getAdversaire(x);
            Borne b = p.getPlateau().getBorne(1);
            b.poser(clan(Couleur.ROUGE, 6), x);
            b.poser(clan(Couleur.ROUGE, 7), x);
            b.poser(clan(Couleur.ROUGE, 8), x);
            b.poser(clan(Couleur.BLEU, 9), y);
            b.poser(clan(Couleur.BLEU, 8), y);
            TroupeElite jk = joker();
            b.poser(jk, y);
            String cas = bonChoix ? "Y choisit BLEU 7 : " : "Y choisit VERT 1 : ";
            check(b.aTroupeNonChoisie(y) && !b.aTroupeNonChoisie(x), cas + "Y doit choisir son Joker");
            check(!p.getBornesRevendicables(x).contains(b),
                    cas + "avant le choix, le Joker de Y compte au mieux (suite couleur 7-8-9)");
            p.passer();
            jk.choisirCouleur(bonChoix ? Couleur.BLEU : Couleur.VERT);
            jk.choisirValeur(bonChoix ? 7 : 1);
            boolean ok = p.revendiquerBorne(b);
            if (bonChoix) {
                check(!ok && !b.estRevendiquee(), cas + "la revendication de X est refusee");
            } else {
                check(ok && b.getProprietaire() == x, cas + "X prend la borne");
            }
            check(jk.estConfiguree() && !b.aTroupeNonChoisie(y), cas + "le choix de Y est definitif");
            check(!p.getBornesRevendicables(x).contains(b), cas + "X ne peut plus revendiquer la borne");
            if (bonChoix) {
                check(!p.revendiquerBorne(b) && !b.estRevendiquee(),
                        cas + "X ne peut pas reessayer pendant le meme tour");
            }
        }
    }

    /** Le joueur humain choisit la couleur et la valeur de sa troupe en revendiquant. */
    static void testConfigurationTroupes() throws Exception {
        Partie p = partieVide();
        Joueur a = p.getJoueurCourant();
        Joueur b = p.getAdversaire(a);
        Borne x = p.getPlateau().getBorne(1);
        x.poser(clan(Couleur.ROUGE, 8), a);
        x.poser(clan(Couleur.ROUGE, 9), a);
        x.poser(clan(Couleur.BLEU, 9), b);
        x.poser(clan(Couleur.VERT, 9), b);
        x.poser(clan(Couleur.JAUNE, 9), b);
        TroupeElite jk = joker();
        jouer(p, jk, x);
        check(p.getBornesRevendicables(a).contains(x),
                "troupe non choisie : elle compte pour sa meilleure valeur (suite couleur)");
        check(!p.getBornesRevendicables(b).contains(x),
                "troupe non choisie : l'adversaire ne peut pas revendiquer");
        jk.choisirCouleur(Couleur.BLEU);
        jk.choisirValeur(7);
        check(!p.revendiquerBorne(x) && !x.estRevendiquee(),
                "troupe mal choisie (suite simple) : revendication refusee");
        check(jk.estConfiguree() && jk.toString().contains("BLEU 7"),
                "troupe mal choisie : le choix reste definitif");
        check(!p.getBornesRevendicables(a).contains(x),
                "troupe mal choisie : la borne n'est plus revendicable par son proprietaire");
        p.changerJoueur();
        p.passer();
        check(p.getBornesRevendicables(b).contains(x) && p.revendiquerBorne(x)
                && x.getProprietaire() == b,
                "troupe mal choisie : l'adversaire en profite et prend la borne");
    }

    static void testEgaliteEtOrdre() throws Exception {
        Partie p = partie(ModePartie.TACTIQUE, false);
        Joueur a = p.getJoueurCourant();
        Joueur b = p.getAdversaire(a);
        viderMainsEtPioches(p);
        Borne b2 = p.getPlateau().getBorne(2);
        Carte a1 = clan(Couleur.ROUGE, 1);
        b2.poser(a1, a);
        b2.poser(clan(Couleur.BLEU, 5), a);
        b2.poser(clan(Couleur.VERT, 9), a);
        b2.poser(clan(Couleur.ROUGE, 2), b);
        b2.poser(clan(Couleur.BLEU, 4), b);
        b2.poser(clan(Couleur.VERT, 9), b);
        check(p.getBornesRevendicables(a).contains(b2) && !p.getBornesRevendicables(b).contains(b2),
                "egalite : le premier a avoir complete gagne");
        b2.retirer(a1, a);
        b2.poser(clan(Couleur.JAUNE, 1), a);
        check(!p.getBornesRevendicables(a).contains(b2) && p.getBornesRevendicables(b).contains(b2),
                "egalite : l'ordre suit la derniere completion");
        b2.poserModeCombat(new CarteModeCombat(nextId++, ModeCombat.COMBAT_DE_BOUE));
        check(b2.getPremierJoueurComplet() == null && p.getBornesRevendicables(a).isEmpty()
                && p.getBornesRevendicables(b).isEmpty(), "Combat de boue : il faut 4 cartes");
    }

    static void testEncapsulation() {
        Partie p = partie(ModePartie.TACTIQUE, true);
        Joueur a = p.getJoueurCourant();
        int ok = 0;
        try { a.getMain().clear(); } catch (UnsupportedOperationException e) { ok++; }
        try { p.getDefausse().add(clan(Couleur.ROUGE, 1)); } catch (UnsupportedOperationException e) { ok++; }
        try { p.getPlateau().getBorne(1).getCartes(a).add(clan(Couleur.ROUGE, 1)); } catch (UnsupportedOperationException e) { ok++; }
        try { p.getPiocheClan().getCartes().clear(); } catch (UnsupportedOperationException e) { ok++; }
        try { p.getPlateau().getBornes().clear(); } catch (UnsupportedOperationException e) { ok++; }
        check(ok == 5, "listes exposees non modifiables (" + ok + "/5)");
    }

    static void mesurerPireCas() {
        Joueur a = new JoueurHumain("A");
        Joueur b = new JoueurHumain("B");
        List<Carte> paquet = paquetComplet(true);
        for (int cas = 0; cas < 2; cas++) {
            Borne borne = new Borne(1);
            borne.initialiserJoueurs(a, b);
            borne.poserModeCombat(new CarteModeCombat(nextId++, ModeCombat.COMBAT_DE_BOUE));
            List<Carte> mes = new ArrayList<>();
            if (cas == 0) {
                // suite couleur 6-7-8-9 : imbattable, toute la recherche est parcourue
                for (Carte c : paquet) {
                    if (c instanceof CarteClan && ((CarteClan) c).getCouleur() == Couleur.ROUGE
                            && ((CarteClan) c).getValeur() >= 6) {
                        mes.add(c);
                    }
                }
            } else {
                borne.poserModeCombat(new CarteModeCombat(nextId++, ModeCombat.COLIN_MAILLARD));
                for (Carte c : paquet) {
                    if (c instanceof CarteClan && ((CarteClan) c).getValeur() == 9 && mes.size() < 4) {
                        mes.add(c);
                    }
                }
            }
            for (Carte c : mes) {
                borne.poser(c, a);
            }
            List<Carte> inconnues = new ArrayList<>(paquet);
            inconnues.removeAll(mes);
            long t0 = System.nanoTime();
            boolean ok = borne.peutRevendiquer(a, inconnues);
            long ms = (System.nanoTime() - t0) / 1000000;
            String nom = cas == 0 ? "Boue, suite couleur 6-9" : "Boue + Colin-Maillard, quatre 9";
            check(ok, "pire cas revendicable : " + nom);
            System.out.println("  pire cas (" + nom + ", " + inconnues.size() + " cartes inconnues) : " + ms + " ms");
            stats.put("pire cas ms : " + nom, (int) ms);
        }
    }

    public static void main(String[] args) throws Exception {
        int nbParties = args.length > 0 ? Integer.parseInt(args[0]) : 1500;
        long graine = args.length > 1 ? Long.parseLong(args[1]) : 20261216L;
        rnd = new Random(graine);
        long debut = System.currentTimeMillis();

        System.out.println("1. Evaluateur contre la reference");
        testEvaluateurDifferentiel(20000);
        System.out.println("2. Revendication anticipee contre la recherche exhaustive");
        testRevendicationAnticipee(3000);
        System.out.println("3. Tests cibles");
        cible("Rempart", () -> testRempart());
        cible("Ravitaillement", () -> testRavitaillementLimite());
        cible("Joker", () -> testJokerScenarios());
        cible("egalite", () -> testEgaliteEtOrdre());
        cible("passer puis revendiquer", () -> testPasserPuisRevendiquer());
        cible("configuration des troupes", () -> testConfigurationTroupes());
        cible("choix des troupes par l'adversaire", () -> testChoixAdversaire());
        cible("encapsulation", () -> testEncapsulation());
        mesurerPireCas();
        System.out.println("4. Parties aleatoires (" + nbParties + ")");
        for (int i = 0; i < nbParties; i++) {
            ModePartie mode = i % 4 == 0 ? ModePartie.BASE : ModePartie.TACTIQUE;
            boolean ext = mode == ModePartie.TACTIQUE && i % 2 == 1;
            int manches = 1 + rnd.nextInt(3);
            jouerPartieAleatoire(mode, ext, manches, i % 3 != 0);
        }

        System.out.println();
        for (Map.Entry<String, Integer> e : stats.entrySet()) {
            System.out.println(String.format("  %-60s %d", e.getKey(), e.getValue()));
        }
        System.out.println();
        if (!echecs.isEmpty()) {
            System.out.println("Echecs par type :");
            for (Map.Entry<String, Integer> e : echecs.entrySet()) {
                System.out.println("  " + e.getValue() + " x " + e.getKey());
            }
        }
        System.out.println("graine " + graine + ", duree " + (System.currentTimeMillis() - debut) / 1000 + " s");
        System.out.println("verifications : " + checks + ", echecs : " + fails);
    }
}
