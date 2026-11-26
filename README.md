# Puissance 4 (Connect 4) — Recherche adversariale en Java

Application Java (Swing) qui implémente le jeu du **Puissance 4** et met en œuvre les algorithmes de **recherche adversariale** vus en cours : **Minimax** et **élagage alpha-bêta**.

![Interface de l'application](docs/report/capture_gui.png)

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Démarrage rapide](#démarrage-rapide)
- [Utilisation](#utilisation)
- [Architecture](#architecture)
- [Les algorithmes](#les-algorithmes)
- [Résultats mesurés](#résultats-mesurés)
- [Sauvegarde d'une partie](#sauvegarde-dune-partie)
- [Structure du dépôt](#structure-du-dépôt)
- [Rapport](#rapport)
- [Limites et pistes d'amélioration](#limites-et-pistes-damélioration)
- [Auteurs](#auteurs)

## Fonctionnalités

| Exigence du devoir | Réalisation |
|---|---|
| Demander de l'aide un nombre limité de fois | Compteur d'aides par joueur (0 à 10), consommé après un calcul réussi |
| Fixer la complexité | 4 niveaux = profondeur de recherche : Facile (2), Moyen (4), Difficile (6), Expert (8) |
| Fixer la stratégie (machine et aide) | Minimax ou Alpha-bêta, réglables **séparément** |
| Jouer à deux ou contre la machine | Deux modes ; le joueur qui commence est rouge |
| Refuser les positionnements non autorisés | `CoupInterditException` : colonne pleine, invalide, partie finie, plus d'aide, plus de pions |
| Sauvegarder / restituer une partie | Fichier `.p4` + vérification de cohérence au chargement |
| Reprendre la hiérarchie du cours | `Move`, `Position`, `GameSearch` et leurs spécialisations |
| Remplacer `alphaBetaHelper` | Méthodes `max_Value(...)` et `min_Value(...)` (diapositive 19) |

## Démarrage rapide

**Prérequis** : un JDK 8 ou plus récent (`javac` doit être disponible).

```bash
# Ubuntu / WSL
sudo apt install openjdk-21-jdk
```

**Compiler et lancer** (depuis la racine du dépôt) :

```bash
javac -d out src/adv/*.java
java -cp out adv.Connect4GUI      # interface graphique
java -cp out adv.Connect4         # version console (colonnes 1 à 7)
```

> Sous WSL, l'interface graphique s'affiche directement avec WSLg (Windows 11).

## Utilisation

1. Dans le panneau **Réglages**, choisissez le mode, qui commence, la complexité, les stratégies et le nombre d'aides.
2. Cliquez sur **Nouvelle partie**.
3. Jouez en cliquant sur une colonne (ou avec les touches `1` à `7`).
4. **Demander de l'aide** surligne la colonne conseillée (selon la stratégie d'aide choisie).
5. **Sauvegarder** / **Charger** enregistrent et restituent la partie.

La ligne *Dernière recherche : N nœuds* permet de comparer l'efficacité des stratégies.

## Architecture

```mermaid
classDiagram
    class Move { <<abstract>> }
    class Position { <<abstract>> }
    class GameSearch { <<abstract>> +alphaBeta() #max_Value() #min_Value() }
    Move <|-- Connect4Move
    Position <|-- Connect4Position
    GameSearch <|-- Connect4
    GameSession --> Connect4
    GameSession --> Connect4Position
    Connect4GUI --> GameSession
    Connect4GUI --> BoardPanel
    GameSession ..> CoupInterditException
```

Principe : **séparer les responsabilités**.

| Classe | Rôle |
|---|---|
| `GameSearch` | Algorithmes de recherche, indépendants du jeu |
| `Connect4` | Règles, fonction d'évaluation, génération des coups |
| `Connect4Position` | Grille 6×7 (`board[ligne * 7 + colonne]`) |
| `GameSession` | Partie en cours : tour, aides, réglages, sauvegarde |
| `Connect4GUI`, `BoardPanel` | Interface Swing et animation (aucune logique de jeu) |

Le calcul de la machine s'exécute dans un `SwingWorker` : l'interface ne se fige jamais, même en profondeur 8.

## Les algorithmes

`alphaBetaHelper` est remplacée par deux méthodes mutuellement récursives :

```java
protected float max_Value(int depth, Position p, boolean player, float alpha, float beta)
protected float min_Value(int depth, Position p, boolean player, float alpha, float beta)
```

- Coupure **bêta** dans un nœud MAX : `v >= beta`.
- Coupure **alpha** dans un nœud MIN : `v <= alpha`.
- **Minimax** = les mêmes méthodes sans coupure ; **Alpha-bêta** = avec coupures. Une seule implémentation, donc une comparaison honnête.
- Les colonnes sont explorées **du centre vers les bords** (`3, 2, 4, 1, 5, 0, 6`) pour maximiser les coupures.
- La fonction d'évaluation parcourt les **69 fenêtres** de 4 cases alignées et pondère les alignements ouverts.
- Les victoires rapides sont préférées (`adjustForDepth`).

## Résultats mesurés

Recherche du premier coup sur grille vide (nombre de nœuds visités) :

| Profondeur | Minimax | Alpha-bêta | Gain | Colonne conseillée |
|---:|---:|---:|---:|:---:|
| 2 | 57 | 21 | ×2,7 | 4 |
| 4 | 2 801 | 175 | ×16 | 4 |
| 6 | 137 257 | 1 285 | ×107 | 4 |
| 8 | 6 634 027 | 9 793 | ×677 | 4 |

Les deux stratégies renvoient **toujours le même coup** : l'élagage ne change pas le résultat, il évite seulement des calculs.

**Reproduire** : choisir la complexité et la stratégie de l'aide, cliquer sur *Nouvelle partie* (grille vide, « Je commence »), puis *Demander de l'aide* et lire le nombre de nœuds.

## Sauvegarde d'une partie

Format texte `java.util.Properties` (`.p4`) : grille, réglages, aides restantes, tour et dernier coup. À la restitution, `verifierCoherence()` refuse tout fichier impossible : pion « en l'air », alternance incorrecte, deux gagnants, nombre d'aides falsifié, etc.

## Structure du dépôt

```text
.
├── README.md
├── .gitignore
├── src/
│   └── adv/                    # code source Java (paquetage adv)
│       ├── Move.java, Position.java, GameSearch.java
│       ├── Connect4Move.java, Connect4Position.java, Connect4.java
│       ├── CoupInterditException.java
│       ├── GameSession.java
│       └── BoardPanel.java, Connect4GUI.java
└── docs/
    └── report/
        ├── rapport.tex         # source LaTeX du rapport
        ├── rapport.pdf         # rapport compilé
        └── capture_gui.png
```

## Rapport

Le rapport complet (théorie, conception, tests, mesures) est dans [`docs/report/rapport.pdf`](docs/report/rapport.pdf).

Pour le recompiler (LaTeX avec le français) :

```bash
sudo apt install texlive-latex-base texlive-latex-recommended texlive-latex-extra texlive-fonts-recommended texlive-lang-french
cd docs/report
pdflatex rapport.tex && pdflatex rapport.tex
```

## Limites et pistes d'amélioration

- Test de victoire **incrémental** (autour du dernier pion) au lieu de 69 fenêtres par nœud.
- Jouer puis défaire le coup au lieu de copier la grille.
- **Table de transposition** et **approfondissement itératif**.
- Meilleur ordre des coups (coup gagnant ou bloquant d'abord).
- Tests automatisés (JUnit) pour les règles et la sauvegarde.

## Auteurs

- **Sara OUHADDOU**
- **Alaa KORCHI**

Projet réalisé dans un cadre académique (stratégies de recherche pour les jeux à deux adversaires).
