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

## Organisation du code

```
src/generique/
├── app/   GeneriqueApp : point d'entrée, chargement d'OpenCV
└── ui/    main.fxml : interface
```

*(Complété au fil du développement — voir `PLAN.md`.)*
