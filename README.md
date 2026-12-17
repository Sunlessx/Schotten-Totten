# Schotten Totten

Projet LO02 (UTT) : le jeu de cartes Schotten Totten en Java, jouable en ligne de commande.

- deux joueurs, humains ou virtuels (trois stratégies : simple, défensive et adaptative)
- variante tactique et cartes d'extension (Mercenaire, Rempart, Ravitaillement)
- partie en plusieurs manches
- pause, sauvegarde et reprise d'une partie

## Lancer le jeu

Java 25 est nécessaire. Dans Eclipse, lancer `package_console.Main`.

En ligne de commande, depuis la racine du projet :

```
javac -encoding UTF-8 -d out src/module-info.java src/package_*/*.java
java -p out -m schottenTotten/package_console.Main
```

## Organisation

| package | contenu |
|---|---|
| `package_carte` | cartes Clan et Tactique, pioche, fabrique |
| `package_plateau` | plateau et bornes |
| `package_combinaison` | évaluation et comparaison des combinaisons |
| `package_joueur` | joueurs, stratégies, actions |
| `package_jeu` | moteur de la partie, sauvegarde |
| `package_console` | interface en ligne de commande |

Les tests du moteur sont dans `tests/` : `TestMoteur` (règles une par une) et `TestApprofondi` (parties aléatoires vérifiées par un oracle indépendant, `java TestApprofondi [nbParties] [graine]`). À compiler avec le résultat de la compilation des sources dans le classpath.
