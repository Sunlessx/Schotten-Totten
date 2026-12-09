package package_joueur;

/**
 * Stratégie simple : à chaque tour, jouer le meilleur coup possible selon
 * l'évaluation de {@link StrategieBase}, sans se préoccuper de l'adversaire
 * (hors comparaison sur les bornes déjà complétées). Elle ne joue que des
 * cartes Clan et des troupes d'élite, revendique toutes les bornes qu'elle
 * peut revendiquer et pioche toujours dans la pioche Clan en priorité.
 */
public class StrategieSimple extends StrategieBase {

    private static final long serialVersionUID = 1L;

    /**
     * Crée une stratégie simple. Elle ne mémorise aucun état propre.
     */
    public StrategieSimple() {
        super();
    }
}
