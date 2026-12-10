/**
 * Le moteur du jeu : déroulement des tours, règles, manches et sauvegarde.
 *
 * <p>{@link package_jeu.Partie} applique toutes les règles et lève une
 * {@link package_jeu.CoupInvalideException} pour tout coup interdit. Elle
 * n'effectue aucune entrée ni sortie, ce qui permet de la piloter depuis
 * plusieurs interfaces. {@link package_jeu.GestionnaireJeu} (patron
 * Singleton) crée, met en pause, sauvegarde et recharge la partie
 * courante.</p>
 */
package package_jeu;
