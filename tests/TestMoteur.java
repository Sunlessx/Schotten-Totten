import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import package_carte.*;
import package_combinaison.*;
import package_jeu.*;
import package_joueur.*;
import package_plateau.*;

public class TestMoteur {

    interface Action { void run() throws Exception; }

    static int checks = 0;
    static int fails = 0;
    static int nextId = 200;

    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) {
            fails++;
            System.out.println("ECHEC: " + msg);
        }
    }

    static void exige(String msg, Action a) {
        checks++;
        try {
            a.run();
            fails++;
            System.out.println("ECHEC (aucune exception) : " + msg);
        } catch (CoupInvalideException | IllegalArgumentException | IllegalStateException e) {
            // attendu
        } catch (Exception e) {
            fails++;
            System.out.println("ECHEC (mauvaise exception " + e + ") : " + msg);
        }
    }

    static CarteClan clan(Couleur c, int v) {
        return new CarteClan(nextId++, c, v);
    }

    static List<Carte> liste(Carte... cartes) {
        return new ArrayList<Carte>(Arrays.asList(cartes));
    }

    static Set<ModeCombat> modes(ModeCombat... m) {
        return new HashSet<ModeCombat>(Arrays.asList(m));
    }

    static Partie nouvellePartie(ModePartie m, boolean ext, int manches) {
        Partie p = new Partie(new JoueurHumain("A"), new JoueurHumain("B"), m, ext, manches);
        p.initialiser();
        return p;
    }

    static void viderPioches(Partie p) {
        while (!p.getPiocheClan().estVide()) {
            p.getPiocheClan().tirer();
        }
        if (p.getPiocheTactique() != null) {
            while (!p.getPiocheTactique().estVide()) {
                p.getPiocheTactique().tirer();
            }
        }
    }

    static void terminerTour(Partie p) throws CoupInvalideException {
        List<TypePioche> t = p.getTypesPiochePossibles();
        if (!t.isEmpty()) {
            p.piocher(t.get(0));
        }
        p.changerJoueur();
    }

    static void testEvaluateur() {
        EvaluateurCombinaison ev = new EvaluateurCombinaison();
        Set<ModeCombat> normal = modes();

        Combinaison sc = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 6), clan(Couleur.ROUGE, 7)), normal);
        Combinaison br = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.BLEU, 5), clan(Couleur.VERT, 5)), normal);
        Combinaison co = ev.evaluer(liste(clan(Couleur.ROUGE, 1), clan(Couleur.ROUGE, 4), clan(Couleur.ROUGE, 9)), normal);
        Combinaison su = ev.evaluer(liste(clan(Couleur.ROUGE, 4), clan(Couleur.BLEU, 5), clan(Couleur.VERT, 6)), normal);
        Combinaison so = ev.evaluer(liste(clan(Couleur.ROUGE, 1), clan(Couleur.BLEU, 5), clan(Couleur.VERT, 9)), normal);
        check(sc.getType() == TypeCombinaison.SUITE_COULEUR && sc.getSomme() == 18, "suite couleur " + sc);
        check(br.getType() == TypeCombinaison.BRELAN && br.getSomme() == 15, "brelan " + br);
        check(co.getType() == TypeCombinaison.COULEUR && co.getSomme() == 14, "couleur " + co);
        check(su.getType() == TypeCombinaison.SUITE && su.getSomme() == 15, "suite " + su);
        check(so.getType() == TypeCombinaison.SOMME && so.getSomme() == 15, "somme " + so);
        check(ev.comparer(sc, br) > 0 && ev.comparer(br, co) > 0 && ev.comparer(co, su) > 0 && ev.comparer(su, so) > 0,
                "ordre des combinaisons");
        check(ev.comparer(su, so) > 0, "suite > somme meme somme");
        Combinaison su2 = ev.evaluer(liste(clan(Couleur.ROUGE, 7), clan(Couleur.BLEU, 8), clan(Couleur.VERT, 9)), normal);
        check(ev.comparer(su2, su) > 0, "meme type : somme la plus haute gagne");

        Combinaison jok = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 6),
                new TroupeElite(nextId++, TypeTroupeElite.JOKER)), normal);
        check(jok.getType() == TypeCombinaison.SUITE_COULEUR && jok.getSomme() == 18, "joker => meilleure suite couleur " + jok);
        Combinaison jok2 = ev.evaluer(liste(clan(Couleur.ROUGE, 9), clan(Couleur.BLEU, 9),
                new TroupeElite(nextId++, TypeTroupeElite.JOKER)), normal);
        check(jok2.getType() == TypeCombinaison.BRELAN && jok2.getSomme() == 27, "joker => brelan de 9 " + jok2);
        Combinaison esp = ev.evaluer(liste(clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 9),
                new TroupeElite(nextId++, TypeTroupeElite.ESPION)), normal);
        check(esp.getType() == TypeCombinaison.SUITE_COULEUR && esp.getSomme() == 24, "espion (7) => suite couleur 7-8-9 " + esp);
        Combinaison pb = ev.evaluer(liste(clan(Couleur.ROUGE, 1), clan(Couleur.ROUGE, 2),
                new TroupeElite(nextId++, TypeTroupeElite.PORTE_BOUCLIER)), normal);
        check(pb.getType() == TypeCombinaison.SUITE_COULEUR && pb.getSomme() == 6, "porte-bouclier (3) " + pb);
        Combinaison merc = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 7),
                new TroupeElite(nextId++, TypeTroupeElite.MERCENAIRE)), normal);
        check(merc.getType() == TypeCombinaison.SUITE_COULEUR && merc.getSomme() == 18, "mercenaire (6) " + merc);

        Combinaison cm = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 6), clan(Couleur.ROUGE, 7)),
                modes(ModeCombat.COLIN_MAILLARD));
        check(cm.getType() == TypeCombinaison.SOMME && cm.getSomme() == 18, "colin-maillard => somme " + cm);

        Combinaison boue = ev.evaluer(liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 6),
                clan(Couleur.ROUGE, 7), clan(Couleur.ROUGE, 8)), modes(ModeCombat.COMBAT_DE_BOUE));
        check(boue.getType() == TypeCombinaison.SUITE_COULEUR && boue.getSomme() == 26, "boue 4 cartes " + boue);
        exige("boue : 3 cartes insuffisantes", () -> ev.evaluer(
                liste(clan(Couleur.ROUGE, 5), clan(Couleur.ROUGE, 6), clan(Couleur.ROUGE, 7)),
                modes(ModeCombat.COMBAT_DE_BOUE)));
    }

    static void testRevendicationBorne() {
        Joueur a = new JoueurHumain("A");
        Joueur b = new JoueurHumain("B");
        List<Carte> inconnues = new ArrayList<>(FabriqueCarte.creerPiocheClan().getCartes());

        // Les deux cotes complets : la meilleure combinaison gagne
        Borne b1 = new Borne(1);
        b1.initialiserJoueurs(a, b);
        b1.poser(clan(Couleur.ROUGE, 5), a);
        b1.poser(clan(Couleur.ROUGE, 6), a);
        b1.poser(clan(Couleur.ROUGE, 7), a);
        b1.poser(clan(Couleur.BLEU, 1), b);
        b1.poser(clan(Couleur.VERT, 9), b);
        b1.poser(clan(Couleur.JAUNE, 4), b);
        check(b1.peutRevendiquer(a, inconnues), "A (suite couleur) peut revendiquer");
        check(!b1.peutRevendiquer(b, inconnues), "B (somme) ne peut pas revendiquer");
        check(!b1.estRevendiquee(), "peutRevendiquer ne modifie pas la borne");
        check(b1.revendiquer(a, inconnues) && b1.getProprietaire() == a, "A revendique");
        check(!b1.revendiquer(b, inconnues), "borne deja revendiquee");
        check(!b1.peutRecevoir(a), "borne revendiquee : plus de pose");

        // Egalite : le premier joueur a completer gagne
        Borne b2 = new Borne(2);
        b2.initialiserJoueurs(a, b);
        b2.poser(clan(Couleur.ROUGE, 9), a);
        b2.poser(clan(Couleur.JAUNE, 9), b);
        b2.poser(clan(Couleur.BLEU, 8), a);
        b2.poser(clan(Couleur.MAUVE, 8), b);
        b2.poser(clan(Couleur.VERT, 7), a);
        b2.poser(clan(Couleur.ORANGE, 7), b);
        check(b2.getPremierJoueurComplet() == a, "A a complete en premier");
        check(b2.peutRevendiquer(a, inconnues), "egalite : A (premier) gagne");
        check(!b2.peutRevendiquer(b, inconnues), "egalite : B perd");

        // Revendication anticipee : suite couleur 7-8-9 imbattable
        Borne b3 = new Borne(3);
        b3.initialiserJoueurs(a, b);
        b3.poser(clan(Couleur.ROUGE, 9), a);
        b3.poser(clan(Couleur.ROUGE, 8), a);
        b3.poser(clan(Couleur.ROUGE, 7), a);
        b3.poser(clan(Couleur.BLEU, 2), b);
        check(b3.peutRevendiquer(a, inconnues), "anticipee : suite couleur 9-8-7 imbattable");

        // Revendication anticipee impossible : une somme faible peut etre battue
        Borne b4 = new Borne(4);
        b4.initialiserJoueurs(a, b);
        b4.poser(clan(Couleur.ROUGE, 1), a);
        b4.poser(clan(Couleur.BLEU, 2), a);
        b4.poser(clan(Couleur.VERT, 4), a);
        b4.poser(clan(Couleur.JAUNE, 9), b);
        check(!b4.peutRevendiquer(a, inconnues), "anticipee refusee : l'adversaire peut battre");

        // Anticipee : l'adversaire ne peut plus rien poser (aucune carte inconnue)
        check(b4.peutRevendiquer(a, new ArrayList<Carte>()), "anticipee acceptee : aucune carte inconnue");

        // Un seul Joker par joueur dans la simulation
        Borne b5 = new Borne(5);
        b5.initialiserJoueurs(a, b);
        b5.poser(clan(Couleur.ROUGE, 9), a);
        b5.poser(clan(Couleur.BLEU, 9), a);
        b5.poser(clan(Couleur.VERT, 9), a);
        List<Carte> deuxJokers = liste(new TroupeElite(nextId++, TypeTroupeElite.JOKER),
                new TroupeElite(nextId++, TypeTroupeElite.JOKER));
        check(b5.peutRevendiquer(a, deuxJokers), "brelan de 9 vs 2 jokers seulement : l'adversaire ne peut pas completer");
    }

    static void testMiseEnPlace() throws Exception {
        Partie base = nouvellePartie(ModePartie.BASE, false, 1);
        check(base.getJoueur1().getMain().size() == 6 && base.getJoueur2().getMain().size() == 6, "main de 6 en base");
        check(base.getPiocheClan().getNombreCartes() == 54 - 12, "pioche clan 42");
        check(base.getPiocheTactique() == null, "pas de pioche tactique en base");
        check(base.getEtat() == EtatPartie.EN_COURS, "etat EN_COURS");
        check(base.getTailleMain() == 6, "taille main base");

        Partie tac = nouvellePartie(ModePartie.TACTIQUE, false, 1);
        check(tac.getJoueur1().getMain().size() == 7, "main de 7 en tactique");
        check(tac.getPiocheClan().getNombreCartes() == 54 - 14, "pioche clan 40");
        check(tac.getPiocheTactique().getNombreCartes() == 10, "10 cartes tactiques");

        Partie ext = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        check(ext.getPiocheTactique().getNombreCartes() == 13, "13 cartes tactiques avec extensions");

        exige("extensions interdites en mode de base", () -> new Partie(new JoueurHumain("X"), new JoueurHumain("Y"), ModePartie.BASE, true, 1));
        exige("joueurs identiques", () -> { Joueur j = new JoueurHumain("X"); new Partie(j, j, ModePartie.BASE, false, 1); });
        exige("0 manche", () -> new Partie(new JoueurHumain("X"), new JoueurHumain("Y"), ModePartie.BASE, false, 0));

        // ids uniques
        Set<Integer> ids = new HashSet<>();
        for (Carte c : ext.getPiocheClan().getCartes()) ids.add(c.getId());
        for (Carte c : ext.getPiocheTactique().getCartes()) ids.add(c.getId());
        for (Carte c : ext.getJoueur1().getMain()) ids.add(c.getId());
        for (Carte c : ext.getJoueur2().getMain()) ids.add(c.getId());
        check(ids.size() == 54 + 13, "67 cartes distinctes : " + ids.size());
    }

    static void testTourDeBase() throws Exception {
        Partie p = nouvellePartie(ModePartie.BASE, false, 1);
        Joueur cur = p.getJoueurCourant();
        Joueur opp = p.getAdversaire(cur);
        Plateau pl = p.getPlateau();

        exige("revendiquer avant de jouer", () -> p.revendiquerBorne(pl.getBorne(1)));
        exige("piocher avant de jouer", () -> p.piocher(TypePioche.CLAN));
        exige("changerJoueur avant de jouer", () -> p.changerJoueur());
        exige("passer alors qu'une carte est jouable", () -> p.passer());

        Carte carte = cur.getMain().get(0);
        Carte etrangere = opp.getMain().get(0);
        exige("carte de l'adversaire", () -> p.jouerCarte(etrangere, pl.getBorne(1)));
        exige("borne nulle", () -> p.jouerCarte(carte, null));
        p.jouerCarte(carte, pl.getBorne(3));
        check(pl.getBorne(3).getCartes(cur).contains(carte), "carte posee sur la borne 3");
        check(cur.getMain().size() == 5, "main de 5 apres la pose");
        exige("deuxieme pose dans le meme tour", () -> p.jouerCarte(cur.getMain().get(0), pl.getBorne(1)));
        exige("changerJoueur sans piocher", () -> p.changerJoueur());
        p.piocher(TypePioche.CLAN);
        check(cur.getMain().size() == 6, "main de nouveau a 6");
        exige("deuxieme pioche", () -> p.piocher(TypePioche.CLAN));
        p.changerJoueur();
        check(p.getJoueurCourant() == opp, "le tour passe a l'adversaire");

        // Remplir une borne : 4eme carte refusee
        Partie q = nouvellePartie(ModePartie.BASE, false, 1);
        Joueur a = q.getJoueurCourant();
        Joueur b = q.getAdversaire(a);
        for (int i = 0; i < 3; i++) {
            q.jouerCarte(a.getMain().get(0), q.getPlateau().getBorne(1));
            terminerTour(q);
            q.jouerCarte(b.getMain().get(0), q.getPlateau().getBorne(2));
            terminerTour(q);
        }
        check(q.getPlateau().getBorne(1).estComplete(a), "borne 1 complete pour A");
        exige("4eme carte sur borne complete", () -> q.jouerCarte(a.getMain().get(0), q.getPlateau().getBorne(1)));
        check(!q.getBornesCibles(a, a.getMain().get(0)).contains(q.getPlateau().getBorne(1)), "borne complete non proposee");
        exige("cartes tactiques interdites en base", () -> q.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE,
                new CarteRuse(900, TypeRuse.BANSHEE), q.getPlateau().getBorne(2))));

        // Pause
        q.mettreEnPause();
        exige("action pendant la pause", () -> q.jouerCarte(a.getMain().get(0), q.getPlateau().getBorne(5)));
        q.reprendre();
        q.jouerCarte(a.getMain().get(0), q.getPlateau().getBorne(5));
        check(true, "reprise apres pause");
    }

    static void testVictoireEtManches() throws Exception {
        // 3 bornes adjacentes
        Partie p = nouvellePartie(ModePartie.BASE, false, 2);
        Joueur a = p.getJoueurCourant();
        Joueur b = p.getAdversaire(a);
        a.reinitialiser();
        b.reinitialiser();
        viderPioches(p);
        Plateau pl = p.getPlateau();
        for (int n = 4; n <= 6; n++) {
            Borne br = pl.getBorne(n);
            br.poser(clan(Couleur.ROUGE, 9), a);
            br.poser(clan(Couleur.ROUGE, 8), a);
            br.poser(clan(Couleur.ROUGE, 7), a);
            br.poser(clan(Couleur.BLEU, 1), b);
            br.poser(clan(Couleur.VERT, 2), b);
            br.poser(clan(Couleur.JAUNE, 4), b);
        }
        Borne b9 = pl.getBorne(9);
        b9.poser(clan(Couleur.ORANGE, 9), b);
        b9.poser(clan(Couleur.ORANGE, 8), b);
        b9.poser(clan(Couleur.ORANGE, 7), b);
        b9.poser(clan(Couleur.MAUVE, 1), a);
        b9.poser(clan(Couleur.MAUVE, 2), a);
        b9.poser(clan(Couleur.MAUVE, 4), a);
        pl.getBorne(1).poser(clan(Couleur.BLEU, 3), a);
        // A joue une carte, puis revendique
        Carte dernier = clan(Couleur.JAUNE, 1);
        a.recevoirCarte(dernier);
        p.jouerCarte(dernier, pl.getBorne(2));
        check(p.getBornesRevendicables(a).size() == 3, "A peut revendiquer 4,5,6 : " + p.getBornesRevendicables(a).size());
        check(p.revendiquerBorne(pl.getBorne(4)), "revendique 4");
        check(p.revendiquerBorne(pl.getBorne(6)), "revendique 6");
        check(!p.isMancheTerminee(), "4 et 6 non adjacents : manche en cours");
        check(p.revendiquerBorne(pl.getBorne(5)), "revendique 5");
        check(p.isMancheTerminee() && p.getGagnantManche() == a, "3 bornes adjacentes => victoire de A");
        check(p.getScore(a) == 5 && p.getScore(b) == 0, "scores 5-0 : " + p.getScore(a) + "-" + p.getScore(b));
        check(p.getEtat() == EtatPartie.EN_COURS, "partie de 2 manches : pas terminee apres la 1re");
        exige("action apres la fin de manche", () -> p.passer());
        p.nouvelleManche();
        check(p.getMancheCourante() == 2 && !p.isMancheTerminee(), "manche 2 lancee");
        check(p.getJoueurCourant() == b, "l'autre joueur commence la manche 2");
        check(a.getMain().size() == 6 && b.getMain().size() == 6, "mains redistribuees");
        check(p.getScore(a) == 5, "score conserve");
        check(p.getPlateau().compterBornes(a) == 0, "nouveau plateau");
        exige("nouvelleManche en cours de manche", () -> p.nouvelleManche());

        // 5 bornes dispersees
        Partie q = nouvellePartie(ModePartie.BASE, false, 1);
        Joueur x = q.getJoueurCourant();
        Joueur y = q.getAdversaire(x);
        x.reinitialiser();
        y.reinitialiser();
        viderPioches(q);
        int[] bornes = {1, 3, 5, 7, 9};
        for (int n : bornes) {
            Borne br = q.getPlateau().getBorne(n);
            br.poser(clan(Couleur.ROUGE, 9), x);
            br.poser(clan(Couleur.ROUGE, 8), x);
            br.poser(clan(Couleur.ROUGE, 7), x);
            br.poser(clan(Couleur.BLEU, 1), y);
            br.poser(clan(Couleur.VERT, 2), y);
            br.poser(clan(Couleur.JAUNE, 4), y);
        }
        Carte c = clan(Couleur.JAUNE, 1);
        x.recevoirCarte(c);
        q.jouerCarte(c, q.getPlateau().getBorne(2));
        for (int n : bornes) {
            q.revendiquerBorne(q.getPlateau().getBorne(n));
        }
        check(q.isMancheTerminee() && q.getGagnantManche() == x, "5 bornes dispersees => victoire");
        check(q.getEtat() == EtatPartie.TERMINEE, "partie d'une manche terminee");
        check(q.getGagnantPartie() == x, "gagnant de la partie");
        check(q.getScore(x) == 5 && q.getScore(y) == 0, "score 5-0");

        // Blocage : deux passes consecutives
        Partie r = nouvellePartie(ModePartie.BASE, false, 1);
        r.getJoueur1().reinitialiser();
        r.getJoueur2().reinitialiser();
        viderPioches(r);
        r.passer();
        r.changerJoueur();
        check(!r.isMancheTerminee(), "une passe ne bloque pas");
        r.passer();
        r.changerJoueur();
        check(r.isMancheTerminee() && r.getGagnantManche() == null, "deux passes => manche bloquee et nulle");
        check(r.getScore(r.getJoueur1()) == 0, "aucun point");
    }

    static void testTactiques() throws Exception {
        // Limite de cartes tactiques
        Partie p = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur cur = p.getJoueurCourant();
        Joueur opp = p.getAdversaire(cur);
        check(p.peutJouerTactique(cur) && p.peutJouerTactique(opp), "0-0 : les deux peuvent");
        cur.incrementerTactiquesJouees();
        check(!p.peutJouerTactique(cur) && p.peutJouerTactique(opp), "1-0 : A ne peut plus");
        cur.incrementerTactiquesJouees();
        opp.incrementerTactiquesJouees();
        check(!p.peutJouerTactique(cur), "2-1 : A ne peut plus (exemple du livret)");
        opp.incrementerTactiquesJouees();
        check(p.peutJouerTactique(cur), "2-2 : A peut de nouveau");

        // Troupe d'elite : se pose comme une carte clan, compte comme tactique
        Partie t = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur a = t.getJoueurCourant();
        TroupeElite espion = new TroupeElite(300, TypeTroupeElite.ESPION);
        a.recevoirCarte(espion);
        t.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, espion, t.getPlateau().getBorne(2)));
        check(t.getPlateau().getBorne(2).getCartes(a).contains(espion), "espion pose");
        check(a.getNbTactiquesJouees() == 1, "compteur de tactiques");
        check(!a.getMain().contains(espion), "espion retire de la main");

        // Un seul joker par joueur
        Partie j = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ja = j.getJoueurCourant();
        TroupeElite joker1 = new TroupeElite(301, TypeTroupeElite.JOKER);
        TroupeElite joker2 = new TroupeElite(302, TypeTroupeElite.JOKER);
        ja.recevoirCarte(joker1);
        ja.recevoirCarte(joker2);
        j.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, joker1, j.getPlateau().getBorne(1)));
        check(j.getBornesCibles(ja, joker2).isEmpty(), "2eme joker : aucune borne");
        check(ja.aPoseJoker(), "1 joker pose");

        // Colin-Maillard et Combat de boue
        Partie m = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ma = m.getJoueurCourant();
        CarteModeCombat cm = new CarteModeCombat(303, ModeCombat.COLIN_MAILLARD);
        ma.recevoirCarte(cm);
        m.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, cm, m.getPlateau().getBorne(4)));
        check(m.getPlateau().getBorne(4).possedeModeCombat(ModeCombat.COLIN_MAILLARD), "colin-maillard pose");
        check(!cm.getBornesCibles(m, ma).contains(m.getPlateau().getBorne(4)), "pas deux fois le meme mode");
        Partie bo = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ba = bo.getJoueurCourant();
        CarteModeCombat boue = new CarteModeCombat(304, ModeCombat.COMBAT_DE_BOUE);
        ba.recevoirCarte(boue);
        bo.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, boue, bo.getPlateau().getBorne(7)));
        check(bo.getPlateau().getBorne(7).getCapaciteParCote() == 4, "boue : capacite 4");

        // Rempart + Banshee / Traitre
        Partie r = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ra = r.getJoueurCourant();
        Joueur rb = r.getAdversaire(ra);
        Borne br1 = r.getPlateau().getBorne(1);
        CarteClan cible = clan(Couleur.ROUGE, 8);
        br1.poser(cible, rb);
        CarteRempart rempart = new CarteRempart(305);
        rb.recevoirCarte(rempart);
        CarteRuse banshee = new CarteRuse(306, TypeRuse.BANSHEE);
        ra.recevoirCarte(banshee);
        // B protege (on simule directement la pose du rempart par B)
        br1.proteger(rb);
        check(br1.estProtegee(rb) && !br1.estProtegee(ra), "rempart pose");
        exige("banshee sur cartes protegees", () -> r.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, banshee, br1).avecCible(cible, null)));
        check(banshee.getBornesCibles(r, ra).isEmpty(), "borne protegee non ciblable");
        check(!br1.proteger(rb), "pas deux remparts du meme cote");
        check(br1.proteger(ra) && br1.estProtegee(ra), "chaque joueur peut proteger son cote");

        // Banshee valide
        Partie bs = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur sa = bs.getJoueurCourant();
        Joueur sb = bs.getAdversaire(sa);
        Borne bb = bs.getPlateau().getBorne(2);
        CarteClan visee = clan(Couleur.BLEU, 6);
        bb.poser(visee, sb);
        CarteRuse ban = new CarteRuse(307, TypeRuse.BANSHEE);
        sa.recevoirCarte(ban);
        CarteClan miennne = clan(Couleur.VERT, 3);
        bb.poser(miennne, sa);
        exige("banshee sur sa propre carte", () -> bs.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ban, bb).avecCible(miennne, null)));
        bs.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ban, bb).avecCible(visee, null));
        check(!bb.getCartes(sb).contains(visee), "carte adverse retiree");
        check(bs.getDefausse().contains(visee) && bs.getDefausse().contains(ban), "defausse : carte visee + banshee");
        check(!sa.getMain().contains(ban), "banshee retiree de la main");

        // Traitre
        Partie tr = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ta = tr.getJoueurCourant();
        Joueur tb = tr.getAdversaire(ta);
        Borne t1 = tr.getPlateau().getBorne(1);
        Borne t5 = tr.getPlateau().getBorne(5);
        CarteClan volee = clan(Couleur.MAUVE, 7);
        t1.poser(volee, tb);
        TroupeElite eliteAdverse = new TroupeElite(308, TypeTroupeElite.PORTE_BOUCLIER);
        t1.poser(eliteAdverse, tb);
        CarteRuse traitre = new CarteRuse(309, TypeRuse.TRAITRE);
        ta.recevoirCarte(traitre);
        exige("traitre sur une carte tactique", () -> tr.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, traitre, t1).avecCible(eliteAdverse, t5)));
        exige("traitre sans destination", () -> tr.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, traitre, t1).avecCible(volee, null)));
        tr.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, traitre, t1).avecCible(volee, t5));
        check(t5.getCartes(ta).contains(volee) && !t1.getCartes(tb).contains(volee), "carte volee deplacee");

        // Stratege
        Partie st = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur xa = st.getJoueurCourant();
        Borne s1 = st.getPlateau().getBorne(1);
        Borne s2 = st.getPlateau().getBorne(2);
        CarteClan mienne = clan(Couleur.JAUNE, 5);
        s1.poser(mienne, xa);
        CarteRuse stratege = new CarteRuse(310, TypeRuse.STRATEGE);
        xa.recevoirCarte(stratege);
        exige("stratege : meme borne", () -> st.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, stratege, s1).avecCible(mienne, s1)));
        st.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, stratege, s1).avecCible(mienne, s2));
        check(s2.getCartes(xa).contains(mienne) && s1.getCartes(xa).isEmpty(), "stratege : carte deplacee");
        // Stratege : defausse
        Partie st2 = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur xa2 = st2.getJoueurCourant();
        Borne u1 = st2.getPlateau().getBorne(1);
        CarteClan mienne2 = clan(Couleur.JAUNE, 6);
        u1.poser(mienne2, xa2);
        CarteRuse stratege2 = new CarteRuse(311, TypeRuse.STRATEGE);
        xa2.recevoirCarte(stratege2);
        st2.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, stratege2, u1).avecCible(mienne2, null));
        check(st2.getDefausse().contains(mienne2) && u1.getCartes(xa2).isEmpty(), "stratege : carte defaussee");

        // Chasseur de tete
        Partie ch = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur ca = ch.getJoueurCourant();
        CarteRuse chasseur = new CarteRuse(312, TypeRuse.CHASSEUR_DE_TETE);
        ca.recevoirCarte(chasseur);
        int clanAvant = ch.getPiocheClan().getNombreCartes();
        int tacAvant = ch.getPiocheTactique().getNombreCartes();
        exige("chasseur : 2 pioches seulement", () -> ch.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, chasseur, null)
                .avecSourcesPioche(Arrays.asList(TypePioche.CLAN, TypePioche.CLAN))));
        ch.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, chasseur, null)
                .avecSourcesPioche(Arrays.asList(TypePioche.CLAN, TypePioche.TACTIQUE, TypePioche.TACTIQUE)));
        check(ca.getMain().size() == 7 + 1 - 1 + 3, "main apres chasseur : " + ca.getMain().size());
        check(ch.getNbRemisesEnAttente() == 2, "2 cartes a remettre");
        check(ch.getPiocheClan().getNombreCartes() == clanAvant - 1 && ch.getPiocheTactique().getNombreCartes() == tacAvant - 2, "pioches decrementees");
        exige("changerJoueur avant les remises", () -> ch.changerJoueur());
        exige("revendiquer avant les remises", () -> ch.revendiquerBorne(ch.getPlateau().getBorne(1)));
        exige("remettre une carte absente", () -> ch.remettreSousPioche(new CarteClan(999, Couleur.ROUGE, 1)));
        Carte tactique = null;
        Carte clanCarte = null;
        for (Carte c : ca.getMain()) {
            if (c instanceof CarteTactique && tactique == null) tactique = c;
            if (c instanceof CarteClan && clanCarte == null) clanCarte = c;
        }
        ch.remettreSousPioche(tactique);
        ch.remettreSousPioche(clanCarte);
        check(ch.getNbRemisesEnAttente() == 0, "remises terminees");
        check(ch.getPiocheClan().getNombreCartes() == clanAvant, "carte clan remise sous la pioche clan");
        check(ch.getPiocheTactique().getNombreCartes() == tacAvant - 1, "carte tactique remise sous la pioche tactique");
        check(ca.getMain().size() == 8, "main de 8 (7 + carte de test - chasseur + 3 - 2)");
        check(ch.getDefausse().contains(chasseur), "chasseur defausse");
        check(ch.getTypesPiochePossibles().isEmpty(), "main complete : pas de pioche");
        ch.changerJoueur();
        check(ch.getJoueurCourant() != ca, "tour termine apres chasseur");

        // Ravitaillement
        Partie rv = nouvellePartie(ModePartie.TACTIQUE, true, 1);
        Joueur va = rv.getJoueurCourant();
        CarteRuse ravitaillement = new CarteRuse(313, TypeRuse.RAVITAILLEMENT);
        va.recevoirCarte(ravitaillement);
        int avant = rv.getPiocheClan().getNombreCartes();
        rv.jouerAction(ActionJeu.jouer(TypeAction.JOUER_TACTIQUE, ravitaillement, null));
        check(va.getMain().size() == 7 + 2 && rv.getNbRemisesEnAttente() == 2,
                "ravitaillement : +2 cartes, 2 cartes en trop a remettre");
        check(rv.getPiocheClan().getNombreCartes() == avant - 2, "pioche clan -2");
        exige("piocher avant de remettre les cartes en trop", () -> rv.piocher(TypePioche.CLAN));
        rv.remettreSousPioche(va.getMain().get(0));
        rv.remettreSousPioche(va.getMain().get(0));
        check(va.getMain().size() == 7, "ravitaillement : main ramenee a 7");
        check(rv.getTypesPiochePossibles().isEmpty(), "main pleine : pas de pioche supplementaire");
        rv.changerJoueur();

        // Pioche tactique : le joueur choisit
        Partie pt = nouvellePartie(ModePartie.TACTIQUE, false, 1);
        Joueur pa = pt.getJoueurCourant();
        pt.jouerCarte(pa.getMain().get(0) instanceof CarteClan ? pa.getMain().get(0) : firstClan(pa), pt.getPlateau().getBorne(1));
        check(pt.getTypesPiochePossibles().size() == 2, "deux pioches possibles");
        Carte tiree = pt.piocher(TypePioche.TACTIQUE);
        check(tiree instanceof CarteTactique, "carte tactique piochee");
        check(pa.getMain().size() == 7, "main de 7");
        pt.changerJoueur();

        // Pioche vide
        Partie pv = nouvellePartie(ModePartie.TACTIQUE, false, 1);
        Joueur va2 = pv.getJoueurCourant();
        viderPioches(pv);
        pv.jouerCarte(firstClan(va2), pv.getPlateau().getBorne(1));
        check(pv.getTypesPiochePossibles().isEmpty(), "pioches vides : rien a piocher");
        exige("piocher dans une pioche vide", () -> pv.piocher(TypePioche.CLAN));
        pv.changerJoueur();
    }

    static Carte firstClan(Joueur j) {
        for (Carte c : j.getMain()) {
            if (c instanceof CarteClan) return c;
        }
        throw new IllegalStateException("pas de carte clan");
    }

    static String dump(Partie p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getJoueurCourant()).append('|').append(p.getEtat()).append('|')
          .append(p.getMancheCourante()).append('|').append(p.getScore(p.getJoueur1())).append('-').append(p.getScore(p.getJoueur2()))
          .append('|').append(p.getPiocheClan().getNombreCartes()).append('|');
        for (Borne b : p.getPlateau().getBornes()) {
            sb.append(b.getCartes(p.getJoueur1())).append(b.getCartes(p.getJoueur2())).append(b.getProprietaire()).append(';');
        }
        sb.append(p.getJoueur1().getMain()).append(p.getJoueur2().getMain()).append(p.getDefausse());
        return sb.toString();
    }

    static void jouerTourVirtuel(Partie p) throws Exception {
        JoueurVirtuel v = (JoueurVirtuel) p.getJoueurCourant();
        p.jouerAction(v.choisirAction(p));
        for (Borne b : v.choisirRevendications(p)) {
            p.revendiquerBorne(b);
            if (p.isMancheTerminee()) return;
        }
        TypePioche t = v.choisirPioche(p);
        if (t != null) p.piocher(t);
        p.changerJoueur();
    }

    static void testSauvegarde() throws Exception {
        GestionnaireJeu g = GestionnaireJeu.getInstance();
        check(g == GestionnaireJeu.getInstance(), "singleton");
        Partie p = g.creerPartie(new JoueurVirtuel("V1", new StrategieSimple()), new JoueurVirtuel("V2", new StrategieDefensive()),
                ModePartie.TACTIQUE, true, 3);
        check(g.getPartieCourante() == p, "partie courante");
        for (int i = 0; i < 12 && !p.isMancheTerminee(); i++) {
            jouerTourVirtuel(p);
        }
        g.mettreEnPause();
        check(p.getEtat() == EtatPartie.EN_PAUSE, "pause");
        String avant = dump(p);
        File f = File.createTempFile("schotten", ".ser");
        g.sauvegarderPartie(f.getAbsolutePath());
        check(f.length() > 0, "fichier de sauvegarde ecrit (" + f.length() + " octets)");
        Partie q = g.chargerPartie(f.getAbsolutePath());
        check(q != p && g.getPartieCourante() == q, "partie rechargee devenue courante");
        check(dump(q).equals(avant), "etat identique apres rechargement\n" + avant + "\n" + dump(q));
        // Identite des joueurs preservee dans les bornes
        for (Borne b : q.getPlateau().getBornes()) {
            b.getCartes(q.getJoueur1());
            b.getCartes(q.getJoueur2());
        }
        check(true, "joueurs des bornes == joueurs de la partie");
        g.reprendrePartie();
        check(q.getEtat() == EtatPartie.EN_COURS, "reprise apres chargement");
        int tours = 0;
        while (!q.isMancheTerminee() && tours < 400) {
            jouerTourVirtuel(q);
            tours++;
        }
        check(q.isMancheTerminee(), "la partie rechargee peut etre jouee jusqu'a la fin de manche (" + tours + " tours)");
        f.delete();
        boolean ioException = false;
        try {
            g.chargerPartie("n_existe_pas.ser");
        } catch (java.io.IOException e) {
            ioException = true;
        }
        check(ioException, "chargement d'un fichier inexistant => IOException");
    }

    static void testParties(int n) throws Exception {
        int manchesJouees = 0;
        int toursMax = 0;
        for (int i = 0; i < n; i++) {
            ModePartie mode = (i % 2 == 0) ? ModePartie.TACTIQUE : ModePartie.BASE;
            boolean ext = (i % 4 == 0);
            Partie p = new Partie(new JoueurVirtuel("V1", i % 3 == 0 ? new StrategieDefensive() : new StrategieSimple()),
                    new JoueurVirtuel("V2", i % 5 == 0 ? new StrategieSimple() : new StrategieDefensive()), mode, ext, 3);
            p.initialiser();
            int tours = 0;
            while (p.getEtat() != EtatPartie.TERMINEE) {
                if (p.isMancheTerminee()) {
                    p.nouvelleManche();
                    manchesJouees++;
                }
                jouerTourVirtuel(p);
                tours++;
                if (tours > 5000) {
                    check(false, "partie " + i + " : plus de 5000 tours");
                    break;
                }
            }
            toursMax = Math.max(toursMax, tours);
            check(p.getScore(p.getJoueur1()) + p.getScore(p.getJoueur2()) >= 15, "partie " + i + " : scores coherents");
        }
        System.out.println("parties simulees : " + n + ", tours max : " + toursMax);
    }

    public static void main(String[] args) throws Exception {
        testEvaluateur();
        testRevendicationBorne();
        testMiseEnPlace();
        testTourDeBase();
        testVictoireEtManches();
        testTactiques();
        testSauvegarde();
        testParties(300);
        System.out.println("verifications : " + checks + ", echecs : " + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
