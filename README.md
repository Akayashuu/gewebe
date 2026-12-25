# Vitrail

Des interfaces Minecraft écrites en balises et en feuilles de style, dessinées par le moteur du jeu. Pas de navigateur embarqué, pas de JavaScript : le comportement s'écrit en Java.

| Module | Rôle |
|---|---|
| `core` | Balisage, feuilles de style, mise en page, clavier et souris. Java pur, sans Minecraft |
| `fabric` | Dessine une vue dans Minecraft 1.21.1 (`ViewScreen`, `GameCanvas`) |
| `raster` | Dessine une page dans un PNG, sans lancer le jeu |
| `showcase` | Mod d'exemple : un bouton « Vitrail » sur l'écran titre |

## Utiliser

```java
View view = new View(Markup.parse(html), Stylesheet.parse(css), letters, new Size(width, height));
view.on(Signal.CLICK, "#buy", event -> buy());
view.find("#energy").orElseThrow().write("170 énergie");
client.setScreen(new ViewScreen(title, view, letters));
```

Modifier un élément (`set`, `write`, `mark`, `append`, `detach`) suffit : la vue se remet en page seule. `write` prend les mots tels quels, un pseudo de joueur ne peut donc pas injecter de balise.

## Ce qui est compris

- **Sélecteurs** : balise, `.classe`, `#id`, `[attribut=valeur]`, descendant, enfant `>`, `:hover`, `:active`, `:focus`, `:disabled`, `:checked`, `:root`, `:first-child`, `:last-child`, `:nth-child(even|odd)`.
- **Mise en page** : `block`, `inline`, `inline-block`, `flex` (retour à la ligne, `gap`, `grow`, `shrink`, marges automatiques), `grid` (`fr`, `repeat`, `auto-fill`, `span`), `absolute`, `relative`, défilement vertical, `z-index`.
- **Valeurs** : `px`, `%`, `em`, `vw`, `vh`, `calc()` avec additions et soustractions, variables `--nom`, `@media` sur la largeur.
- **Dessin** : dégradés à deux couleurs, coins arrondis, bordures, ombres, opacité, points de suspension, transitions.
- **Champs** : texte, case à cocher, bouton, passage au suivant avec Tab.
- **Images** : `src="item:minecraft:diamond"` pour un objet, `src="mod:textures/x.png"` pour une texture.

Une propriété ou une valeur inconnue est refusée au chargement, avec la ligne et la colonne.

## Ce qui diffère du web

- Les marges ne fusionnent pas et `width` compte toujours la bordure et le padding.
- `absolute` se place par rapport au parent direct.
- Pas encore : `@keyframes`, `transform`, défilement horizontal, sélection de texte, curseur `range`, listes déroulantes, coins arrondis différents par angle, fond derrière un `span` dans une phrase.

## Commandes

```sh
./gradlew check assemble
./gradlew :raster:installDist
raster/build/install/raster/bin/raster page.html page.css police.ttf image.png 480 270
```
