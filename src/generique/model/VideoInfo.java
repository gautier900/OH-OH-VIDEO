package generique.model;

/**
 * Caractéristiques d'une vidéo, lues une seule fois à l'ouverture.
 *
 * @param width          largeur d'une image, en pixels
 * @param height         hauteur d'une image, en pixels
 * @param framesPerSecond nombre d'images par seconde
 * @param frameCount     nombre total d'images
 */
public record VideoInfo(int width, int height, double framesPerSecond, int frameCount) {

    /**
     * Refuse les valeurs impossibles : un VideoInfo existant est toujours cohérent,
     * donc le reste du code n'a pas à revérifier.
     */
    public VideoInfo {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Dimensions invalides : " + width + "x" + height);
        }
        if (framesPerSecond <= 0) {
            throw new IllegalArgumentException("Nombre d'images par seconde invalide : " + framesPerSecond);
        }
        if (frameCount <= 0) {
            throw new IllegalArgumentException("Nombre d'images invalide : " + frameCount);
        }
    }

    /** Durée totale de la vidéo, en secondes. */
    public double durationSeconds() {
        return frameCount / framesPerSecond;
    }
}
