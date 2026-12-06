/**
 * Les cartes du jeu et leurs pioches.
 *
 * <p>Les cartes Clan ({@link package_carte.CarteClan}) ont une couleur et une
 * valeur. Les cartes Tactique ({@link package_carte.CarteTactique}) sont de
 * trois familles : les troupes d'élite, les modes de combat et les ruses,
 * plus le Rempart de l'extension. Chaque carte Tactique connaît les bornes où
 * elle peut être jouée et applique elle-même son effet, ce qui permet
 * d'ajouter une carte sans modifier le moteur.</p>
 *
 * <p>{@link package_carte.FabriqueCarte} construit les pioches de départ.</p>
 */
package package_carte;
