package generique.video;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Formats de vidéo que l'application sait écrire, avec le codec OpenCV associé.
 * <p>
 * Le format est déduit de l'extension du fichier de sortie choisi par l'utilisateur.
 */
public enum OutputFormat {

    /** MPEG-4 Part 2 : le codec le plus sûr avec OpenCV, lu par tous les lecteurs courants. */
    MP4("mp4", "mp4v"),

    /** Motion JPEG : chaque image est un JPEG, fichier plus gros mais très compatible. */
    AVI("avi", "MJPG");

    private final String extension;
    private final String fourcc;

    OutputFormat(String extension, String fourcc) {
        this.extension = extension;
        this.fourcc = fourcc;
    }

    /** Code à 4 lettres qui désigne le codec auprès d'OpenCV (ex. « mp4v »). */
    public String fourcc() {
        return fourcc;
    }

    public String extension() {
        return extension;
    }

    /** Trouve le format correspondant à l'extension du fichier, sans tenir compte des majuscules. */
    public static Optional<OutputFormat> fromPath(Path file) {
        String fileName = file.getFileName().toString().toLowerCase(Locale.ROOT);
        for (OutputFormat format : values()) {
            if (fileName.endsWith("." + format.extension)) {
                return Optional.of(format);
            }
        }
        return Optional.empty();
    }
}
