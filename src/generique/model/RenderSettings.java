package generique.model;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Tous les réglages d'un traitement, regroupés en un seul objet immuable.
 * L'interface le construit, le moteur le lit : c'est le seul lien entre les deux.
 *
 * @param inputVideo                vidéo d'origine
 * @param creditsText               fichier texte contenant les lignes du générique
 * @param outputVideo               vidéo à produire
 * @param scrollSpeedPixelsPerSecond vitesse de défilement, en pixels par seconde
 * @param fontSizePixels            taille de la police, en pixels
 * @param style                     générique droit ou en perspective
 * @param keepOriginalAudio         recopier la bande son d'origine dans la vidéo produite
 */
public record RenderSettings(
        Path inputVideo,
        Path creditsText,
        Path outputVideo,
        double scrollSpeedPixelsPerSecond,
        int fontSizePixels,
        CreditsStyle style,
        boolean keepOriginalAudio) {

    public RenderSettings {
        Objects.requireNonNull(inputVideo, "inputVideo");
        Objects.requireNonNull(creditsText, "creditsText");
        Objects.requireNonNull(outputVideo, "outputVideo");
        Objects.requireNonNull(style, "style");
        if (scrollSpeedPixelsPerSecond <= 0) {
            throw new IllegalArgumentException("La vitesse doit être positive : " + scrollSpeedPixelsPerSecond);
        }
        if (fontSizePixels <= 0) {
            throw new IllegalArgumentException("La taille de police doit être positive : " + fontSizePixels);
        }
    }
}
