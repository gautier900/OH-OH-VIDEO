package generique.video;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import generique.exception.VideoProcessingException;
import generique.io.CreditsTextReader;
import generique.model.RenderSettings;
import generique.model.VideoInfo;
import generique.render.CreditsRenderer;
import generique.render.FrameCompositor;
import generique.render.ScrollPositionCalculator;
import org.opencv.core.Mat;

/**
 * Le moteur : lit la vidéo image par image, incruste le générique sur les
 * dernières secondes et écrit le résultat, avec la bande son d'origine si demandé.
 * <p>
 * Pour l'instant : générique droit uniquement, sans progression
 * (ajoutés aux étapes 11 et 12).
 */
public final class CreditsVideoProcessor {

    /** Préfixe du fichier muet intermédiaire ; le point le rend caché sous Linux. */
    private static final String SILENT_VIDEO_PREFIX = ".sans-son-";

    private final AudioMuxer audioMuxer = new AudioMuxer();

    /**
     * @throws VideoProcessingException pour toute erreur prévisible (fichiers, codec, ffmpeg...),
     *                                  avec un message destiné à l'utilisateur
     */
    public void process(RenderSettings settings) throws VideoProcessingException {
        // Vérifications rapides d'abord : en cas d'erreur, aucun fichier n'a encore été créé.
        checkOutputDiffersFromInput(settings.inputVideo(), settings.outputVideo());
        OutputFormat.of(settings.outputVideo());
        List<String> creditsLines = CreditsTextReader.read(settings.creditsText());

        if (settings.keepOriginalAudio()) {
            renderWithOriginalAudio(settings, creditsLines);
        } else {
            renderVideo(settings, creditsLines, settings.outputVideo());
        }
    }

    /**
     * Les 3 étapes de l'annexe du sujet : OpenCV écrit une vidéo muette temporaire,
     * ffmpeg y ajoute le son d'origine, puis la vidéo temporaire est supprimée.
     */
    private void renderWithOriginalAudio(RenderSettings settings, List<String> creditsLines)
            throws VideoProcessingException {
        audioMuxer.checkFfmpegAvailable();
        Path silentVideo = silentVideoPathFor(settings.outputVideo());
        try {
            renderVideo(settings, creditsLines, silentVideo);
            audioMuxer.copyAudio(silentVideo, settings.inputVideo(), settings.outputVideo());
        } finally {
            deleteIfPresent(silentVideo); // même en cas d'erreur : ne jamais laisser traîner ce fichier
        }
    }

    /** Lit la vidéo d'origine, incruste le générique et écrit les images dans {@code target}. */
    private void renderVideo(RenderSettings settings, List<String> creditsLines, Path target)
            throws VideoProcessingException {
        try (VideoReader reader = VideoReader.open(settings.inputVideo());
             VideoFileWriter writer = VideoFileWriter.create(target, reader.info())) {
            VideoInfo info = reader.info();
            Mat credits = new CreditsRenderer(settings.fontSizePixels(), info.width()).render(creditsLines);
            ScrollPositionCalculator scroll = new ScrollPositionCalculator(info.height(), credits.rows(),
                    info.durationSeconds(), settings.scrollSpeedPixelsPerSecond());

            try {
                copyFramesWithCredits(reader, writer, credits, scroll, info.framesPerSecond());
            } finally {
                credits.release();
            }
        }
    }

    private void copyFramesWithCredits(VideoReader reader, VideoFileWriter writer, Mat credits,
                                       ScrollPositionCalculator scroll, double framesPerSecond) {
        Mat frame = new Mat();
        try {
            int frameIndex = 0;
            while (reader.readNextFrame(frame)) {
                double timeSeconds = frameIndex / framesPerSecond;
                if (scroll.isVisibleAt(timeSeconds)) {
                    int top = (int) Math.round(scroll.creditsTopAt(timeSeconds));
                    FrameCompositor.overlay(frame, credits, top);
                }
                writer.write(frame);
                frameIndex++;
            }
        } finally {
            frame.release();
        }
    }

    /**
     * Le fichier muet est placé à côté de la sortie : le dossier a déjà été vérifié,
     * et il garde la même extension, donc le même format.
     */
    private static Path silentVideoPathFor(Path output) {
        return output.resolveSibling(SILENT_VIDEO_PREFIX + output.getFileName());
    }

    private static void deleteIfPresent(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Pas bloquant pour l'utilisateur : la vidéo finale est déjà produite (ou l'erreur d'origine
            // est plus importante). On le signale seulement pour le débogage.
            System.err.println("Impossible de supprimer le fichier temporaire " + file + " : " + e.getMessage());
        }
    }

    /** Écrire dans la vidéo qu'on est en train de lire la détruirait. */
    private static void checkOutputDiffersFromInput(Path input, Path output) throws VideoProcessingException {
        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())) {
            throw new VideoProcessingException(
                    "Le fichier de sortie doit être différent de la vidéo d'origine, sinon elle serait écrasée.");
        }
    }
}
