package generique.video;

import java.nio.file.Files;
import java.nio.file.Path;

import generique.exception.VideoProcessingException;
import generique.model.VideoInfo;
import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

/**
 * Ouvre une vidéo avec OpenCV et donne accès à ses caractéristiques.
 * <p>
 * S'utilise dans un try-with-resources, pour que la vidéo soit toujours
 * refermée, même en cas d'erreur :
 * <pre>{@code
 * try (VideoReader reader = VideoReader.open(chemin)) {
 *     VideoInfo info = reader.info();
 * }
 * }</pre>
 */
public final class VideoReader implements AutoCloseable {

    private final VideoCapture capture;
    private final VideoInfo info;

    private VideoReader(VideoCapture capture, VideoInfo info) {
        this.capture = capture;
        this.info = info;
    }

    /**
     * Ouvre la vidéo et lit ses caractéristiques.
     *
     * @throws VideoProcessingException si le fichier est absent ou si OpenCV ne sait pas le lire
     */
    public static VideoReader open(Path videoFile) throws VideoProcessingException {
        checkFileIsReadable(videoFile);

        VideoCapture capture = new VideoCapture(videoFile.toString());
        if (!capture.isOpened()) {
            capture.release();
            throw new VideoProcessingException("Impossible de lire la vidéo « " + videoFile.getFileName()
                    + " » : le format n'est pas reconnu ou le fichier est endommagé.");
        }

        try {
            return new VideoReader(capture, readInfo(capture, videoFile));
        } catch (VideoProcessingException e) {
            capture.release();
            throw e;
        }
    }

    /** Caractéristiques de la vidéo, lues à l'ouverture. */
    public VideoInfo info() {
        return info;
    }

    /**
     * Lit l'image suivante dans {@code frame}, qui est réutilisée d'un appel à l'autre
     * pour ne pas allouer une nouvelle image à chaque fois.
     *
     * @return {@code false} quand il n'y a plus d'image à lire
     */
    public boolean readNextFrame(Mat frame) {
        return capture.read(frame);
    }

    /** Libère la vidéo. Appelé automatiquement à la fin d'un try-with-resources. */
    @Override
    public void close() {
        capture.release();
    }

    /**
     * On vérifie le fichier côté Java avant d'appeler OpenCV : OpenCV ne dit pas
     * POURQUOI il échoue, alors qu'ici on peut donner un message précis.
     */
    private static void checkFileIsReadable(Path videoFile) throws VideoProcessingException {
        if (!Files.exists(videoFile)) {
            throw new VideoProcessingException("Le fichier vidéo est introuvable : " + videoFile);
        }
        if (!Files.isRegularFile(videoFile)) {
            throw new VideoProcessingException("Ce chemin n'est pas un fichier vidéo : " + videoFile);
        }
        if (!Files.isReadable(videoFile)) {
            throw new VideoProcessingException("Le fichier vidéo n'est pas accessible en lecture : " + videoFile);
        }
    }

    /**
     * OpenCV renvoie 0 (ou une valeur négative) quand il ne connaît pas une propriété.
     * On le détecte ici pour ne jamais construire un VideoInfo incohérent.
     */
    private static VideoInfo readInfo(VideoCapture capture, Path videoFile) throws VideoProcessingException {
        int width = (int) capture.get(Videoio.CAP_PROP_FRAME_WIDTH);
        int height = (int) capture.get(Videoio.CAP_PROP_FRAME_HEIGHT);
        double framesPerSecond = capture.get(Videoio.CAP_PROP_FPS);
        int frameCount = (int) capture.get(Videoio.CAP_PROP_FRAME_COUNT);

        if (width <= 0 || height <= 0 || framesPerSecond <= 0 || frameCount <= 0) {
            throw new VideoProcessingException("Les caractéristiques de la vidéo « " + videoFile.getFileName()
                    + " » sont illisibles (dimensions, images par seconde ou durée inconnues).");
        }
        return new VideoInfo(width, height, framesPerSecond, frameCount);
    }
}
