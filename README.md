# Générique vidéo

Application JavaFX + OpenCV qui incruste un générique défilant (droit ou en perspective)
sur la fin d'une vidéo, en conservant la bande son d'origine.

Projet de Programmation Multimédia, BUT Informatique S5 (IUT Belfort-Montbéliard).
Sujet : https://info.iut-bm.univ-fcomte.fr/staff/perrot/DUT-INFO/S5/PMMEDIA/PROJET2026/index.html

## Prérequis

| Outil | Version testée | Emplacement attendu |
|---|---|---|
| JDK | 21 | `/usr/lib/jvm/java-21-openjdk-amd64` |
| JavaFX SDK | 21.0.13 | `/etc/javafx-sdk-21.0.13/lib` |
| OpenCV (Java) | 4.6.0 | jar `/usr/share/java/opencv4/opencv-460.jar`, natif `/usr/lib/jni` |
| ffmpeg | 6.1.1 | dans le `PATH` (nécessaire seulement pour conserver le son) |

Si vos chemins diffèrent, adaptez `.idea/libraries/*.xml` et la configuration de lancement.

## Lancer le projet

Ouvrir le dossier dans IntelliJ IDEA, puis lancer la configuration **GeneriqueApp**.
Elle passe les options suivantes à la JVM :

```
--module-path /etc/javafx-sdk-21.0.13/lib --add-modules javafx.controls,javafx.fxml -Djava.library.path=/usr/lib/jni
```

## Conservation de la bande son

OpenCV ne gère que les images. Quand l'option est cochée :

1. OpenCV écrit une vidéo muette temporaire (`.sans-son-<nom>`, à côté de la sortie) ;
2. ffmpeg y recopie la piste audio d'origine, sans réencodage
   (`-map 0:v:0 -map 1:a? -c:v copy -c:a copy -shortest`) ;
3. le fichier temporaire est supprimé, même en cas d'erreur.

Une vidéo d'origine sans piste audio donne simplement une vidéo muette. Si ffmpeg est absent,
l'erreur est signalée avant le traitement.

## Tests unitaires

JUnit 5.11.4 (librairie IntelliJ `junit-jupiter`, jars pris dans le dépôt Maven local `~/.m2`).
Les tests sont dans `test/` ; on les lance avec la configuration **Tous les tests**.

## Données de test

Les vidéos de test ne sont pas versionnées : on les génère avec

```
./donnees-test/generer-videos.sh
```

| Fichier | Contenu | Sert à tester |
|---|---|---|
| `test.mp4` | Mire 640×360, 25 i/s, 5 s, **sans son** | Vidéo sans piste audio ; vidéo trop courte pour le générique |
| `test-audio.mp4` | Même mire, 5 s, sinus 440 Hz | Conservation du son (commande de l'annexe) |
| `test-long-audio.mp4` | Même mire, 30 s, sinus 440 Hz | Générique complet, droit et en perspective |
| `generique-court.txt` | 6 lignes | Cas simple |
| `generique-long.txt` | 36 lignes, lignes vides, accents, ligne trop large | Espacements, UTF-8, dépassement de largeur |

## Format du fichier de générique

- Texte brut encodé en **UTF-8** (les autres encodages sont refusés avec un message clair).
- Une ligne du fichier = une ligne du générique ; les lignes vides servent d'espacement.
- Les lignes vides au début et à la fin du fichier sont ignorées.
- Une ligne trop large pour la vidéo est coupée automatiquement entre deux mots.

## Organisation du code

```
src/generique/
├── app/        GeneriqueApp : point d'entrée, chargement d'OpenCV
├── model/      CreditsStyle, VideoInfo, RenderSettings : données du traitement
├── exception/  VideoProcessingException : erreur avec message pour l'utilisateur
├── io/         CreditsTextReader : lecture du fichier texte du générique (UTF-8)
├── render/     CreditsRenderer : dessin du générique complet dans une image transparente (Java2D)
│               MatConverter : conversion BufferedImage (ABGR) → Mat OpenCV (BGRA)
│               ScrollPositionCalculator : position du générique en fonction du temps
│               FrameCompositor : superposition d'une image transparente sur une image vidéo
├── video/      VideoReader : ouverture d'une vidéo, caractéristiques, lecture image par image
│               VideoFileWriter : écriture d'une vidéo image par image
│               OutputFormat : formats de sortie (.mp4 → mp4v, .avi → MJPG)
│               CreditsVideoProcessor : le moteur (lire → incruster → écrire → son)
│               AudioMuxer : recopie de la bande son d'origine avec ffmpeg
└── ui/         main.fxml : interface
```

*(Complété au fil du développement — voir `PLAN.md`.)*
