# Plan de développement — Générique vidéo (JavaFX + OpenCV)

Sujet : https://info.iut-bm.univ-fcomte.fr/staff/perrot/DUT-INFO/S5/PMMEDIA/PROJET2026/index.html

Projet réalisé seul : on fait d'abord **tout le minimum demandé**, les bonus viennent après.

## Décisions validées

| Sujet | Choix | Raison |
|---|---|---|
| Configuration | Librairies IntelliJ (comme les TP), pas de Maven | OpenCV est un jar + une lib native locale |
| Environnement | JDK 21, JavaFX SDK 21.0.13 (`/etc/javafx-sdk-21.0.13/lib`), OpenCV 4.6.0 (`/usr/share/java/opencv4/opencv-460.jar`, natif `/usr/lib/jni`), ffmpeg 6.1.1 | Vérifié le 01/12/2026 : lecture, écriture (mp4v / avc1 / MJPG) et remux audio OK |
| Unité de vitesse | px/s | Intuitive, cohérente avec la taille de police en px |
| Début du générique | Calculé pour que la dernière ligne sorte de l'écran pile à la fin de la vidéo ; si la vidéo est trop courte → départ à 0 + avertissement | Pas de durée à saisir, résultat toujours propre |
| Rendu du texte | Java2D (`Graphics2D` sur `BufferedImage`), converti en `Mat` | Fonctionne hors du thread JavaFX (contrairement à `snapshot()`) |
| IHM | FXML + contrôleur | Séparation vue / logique, éditable dans SceneBuilder |
| Qualité | JUnit 5 sur les classes de calcul, git avec un commit par étape, skill `clean-code` | Bonnes pratiques, progression visible |

## Architecture visée

```
src/
├── app/       GeneriqueApp              point d'entrée JavaFX, charge OpenCV
├── model/     RenderSettings (record)   tous les réglages
│              CreditsStyle (enum)       STRAIGHT / PERSPECTIVE
│              VideoInfo (record)        largeur, hauteur, fps, nb frames, durée
├── io/        CreditsTextReader         lecture du fichier texte
├── render/    CreditsRenderer           texte complet → une grande image (une seule fois)
│              ScrollPositionCalculator  position verticale = f(temps)
│              FrameCompositor           superposition avec transparence
│              PerspectiveWarper         rectangle → trapèze
├── video/     VideoReader, CreditsVideoProcessor   boucle lire → incruster → écrire
│              AudioMuxer                appel ffmpeg
├── ui/        MainController + main.fxml
│              ProcessingTask            traitement en arrière-plan (Task JavaFX)
└── exception/ VideoProcessingException  message lisible par l'utilisateur
```

Principe clé : **le moteur ne connaît pas l'interface** (testable sans fenêtre).

## Étapes

### Phase 0 — Fondations
- [x] 1. Mise en place du projet : config IntelliJ, packages, `git init` + `.gitignore`, README squelette
- [x] 2. Fichiers de test : `test.mp4` (muette), `test-audio.mp4`, `test-long-audio.mp4`, 2 fichiers texte de générique

### Phase 1 — Moteur vidéo
- [x] 3. Modèle : `RenderSettings`, `CreditsStyle`, `VideoInfo`, exception métier
- [x] 4. Lecture des infos vidéo (`VideoCapture`) + erreurs « fichier absent », « vidéo illisible »
- [x] 5. Copie vidéo à l'identique + erreurs « codec indisponible », « sortie impossible »
- [x] 6. Lecture du fichier texte (UTF-8, lignes vides conservées)
- [ ] 7. Rendu du texte en image (Java2D → `Mat`)
- [ ] 8. Calcul de la position (tests JUnit)
- [ ] 9. Incrustation du générique droit → premier générique visible

### Phase 2 — Son et perspective
- [ ] 10. Conservation du son (ffmpeg via `ProcessBuilder`, fichier temporaire, vidéo sans audio, ffmpeg absent)
- [ ] 11. Effet de perspective (`getPerspectiveTransform` + `warpPerspective`, points en constantes documentées)
- [ ] 12. Assemblage du moteur `CreditsVideoProcessor` + progression

### Phase 3 — Interface JavaFX
- [ ] 13. Formulaire FXML (les 9 éléments demandés)
- [ ] 14. Validation des entrées avant lancement
- [ ] 15. Traitement en arrière-plan (`Task`), barre de progression, erreurs en boîte de dialogue

### Phase 4 — Finition et oral
- [ ] 16. Jeux d'essai complets (les 6 tests du sujet) et résultats notés
- [ ] 17. README + document des choix techniques (architecture, OpenCV, rendu, limites, améliorations)
- [ ] 18. *(Plus tard)* Bonus : couleur, police, fondu, multi-formats, sauvegarde des paramètres, annulation

## Squelette fourni (`VideoGrabSkel-20261201/`)

Démo webcam OpenCV + JavaFX (L. De Russis). **Laissé tel quel, hors des sources compilées** ; on y pioche au moment des étapes.

| Élément du squelette | Étape | Usage |
|---|---|---|
| `VideoGrabDemo` : `static { System.loadLibrary(...) }`, chargement FXML, `setOnCloseRequest` | 1 et 13 | Base de `GeneriqueApp` |
| `matToBufferedImage` (copie via `DataBufferByte`) | 7 | Même technique, **dans l'autre sens** (BufferedImage → Mat) et en 4 canaux (BGRA) |
| `capture.isOpened()`, `read(frame)`, `frame.empty()`, `release()` | 4 et 5 | Lecture de la vidéo, libération des ressources |
| `onFXThread` / `Platform.runLater` | 15 | Remplacé par `Task` (`updateProgress`, `updateMessage`), même idée |
| `mat2Image` + `ImageView` | 18 (bonus) | Aperçu d'une frame dans l'IHM |

À ne **pas** reprendre :
- le timer `ScheduledExecutorService` à 33 ms : il sert au temps réel de la webcam, alors qu'on traite un fichier le plus vite possible ;
- `matToJavaFXImage` (encodage PNG, lent et inutilisé) ;
- la `Box` 3D du FXML ;
- `catch (Exception)` + `return null` : on lèvera une exception métier avec un message clair.

À savoir : `matToBufferedImage` ne gère que 1 ou 3 canaux. Avec un `Mat` BGRA (4 canaux), le tableau ne serait pas à la bonne taille et la copie planterait.
