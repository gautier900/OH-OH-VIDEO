package generique.exception;

/**
 * Erreur prévisible pendant un traitement (fichier absent, vidéo illisible,
 * codec indisponible, sortie impossible à créer...).
 * <p>
 * Le message est écrit pour l'utilisateur final : l'interface l'affiche tel quel.
 * La cause technique éventuelle est conservée pour le débogage.
 */
public class VideoProcessingException extends Exception {

    private static final long serialVersionUID = 1L;

    public VideoProcessingException(String userMessage) {
        super(userMessage);
    }

    public VideoProcessingException(String userMessage, Throwable cause) {
        super(userMessage, cause);
    }
}
