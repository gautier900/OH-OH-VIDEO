package generique.video;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

import generique.exception.VideoProcessingException;
import generique.model.VideoInfo;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.videoio.VideoWriter;

/**
 * Écrit une vidéo image par image avec OpenCV.
 * <p>
 * Nommée VideoFileWriter pour ne pas être confondue avec {@link VideoWriter} d'OpenCV,
 * qu'elle utilise. S'utilise dans un try-with-resources : le fichier n'est complet
 * et lisible qu'une fois {@link #close()} appelé.
 */
public final class VideoFileWriter implements AutoCloseable {

    private final VideoWriter writer;
    private final Size frameSize;

    private VideoFileWriter(VideoWriter writer, Size frameSize) {
        this.writer = writer;
        this.frameSize = frameSize;
    }

    /**
     * Crée le fichier de sortie, avec les mêmes dimensions et la même cadence que {@code source}.
     *
     * @throws VideoProcessingException si le format n'est pas pris en charge, si le dossier
     *                                  n'est pas accessible ou si le codec est indisponible
     */
    public static VideoFileWriter create(Path outputFile, VideoInfo source) throws VideoProcessingException {
        OutputFormat format = OutputFormat.fromPath(outputFile).orElseThrow(() -> new VideoProcessingException(
                "Format de sortie non pris en charge : « " + outputFile.getFileName()
                        + " ». Extensions acceptées : " + acceptedExtensions() + "."));
        checkCanWrite(outputFile);

        Size frameSize = new Size(source.width(), source.height());
        VideoWriter writer = new VideoWriter(outputFile.toString(), fourccCode(format),
                source.framesPerSecond(), frameSize);
        if (!writer.isOpened()) {
            writer.release();
            throw new VideoProcessingException("Impossible de créer la vidéo « " + outputFile.getFileName()
                    + " » : le codec " + format.fourcc() + " n'est pas disponible sur cette machine.");
        }
        return new VideoFileWriter(writer, frameSize);
    }

    /**
     * Ajoute une image à la fin de la vidéo.
     * <p>
     * OpenCV ignore SANS erreur une image qui n'a pas la bonne taille : on obtiendrait
     * une vidéo vide sans comprendre pourquoi. On vérifie donc nous-mêmes.
     */
    public void write(Mat frame) {
        if (!frame.size().equals(frameSize)) {
            throw new IllegalArgumentException("Image de taille " + frame.size()
                    + " alors que la vidéo attend " + frameSize);
        }
        writer.write(frame);
    }

    /** Termine et ferme le fichier. Sans cet appel, la vidéo produite est illisible. */
    @Override
    public void close() {
        writer.release();
    }

    private static void checkCanWrite(Path outputFile) throws VideoProcessingException {
        Path folder = outputFile.toAbsolutePath().getParent();
        if (folder == null || !Files.isDirectory(folder)) {
            throw new VideoProcessingException("Le dossier de destination n'existe pas : " + folder);
        }
        if (!Files.isWritable(folder)) {
            throw new VideoProcessingException("Impossible d'écrire dans le dossier : " + folder);
        }
        if (Files.isDirectory(outputFile)) {
            throw new VideoProcessingException("La sortie choisie est un dossier, pas un fichier : " + outputFile);
        }
        if (Files.exists(outputFile) && !Files.isWritable(outputFile)) {
            throw new VideoProcessingException("Le fichier de sortie existe et ne peut pas être remplacé : "
                    + outputFile);
        }
    }

    private static int fourccCode(OutputFormat format) {
        String code = format.fourcc();
        return VideoWriter.fourcc(code.charAt(0), code.charAt(1), code.charAt(2), code.charAt(3));
    }

    private static String acceptedExtensions() {
        return Arrays.stream(OutputFormat.values())
                .map(format -> "." + format.extension())
                .collect(Collectors.joining(", "));
    }
}
