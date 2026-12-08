package generique.video;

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
 * dernières secondes et écrit le résultat.
 * <p>
 * Pour l'instant : générique droit uniquement, sans son ni progression
 * (ajoutés aux étapes 10 à 12).
 */
public final class CreditsVideoProcessor {

    /**
     * @throws VideoProcessingException pour toute erreur prévisible (fichiers, codec...),
     *                                  avec un message destiné à l'utilisateur
     */
    public void process(RenderSettings settings) throws VideoProcessingException {
        checkOutputDiffersFromInput(settings.inputVideo(), settings.outputVideo());
        // Le texte est lu en premier : en cas d'erreur, aucun fichier de sortie n'a encore été créé.
        List<String> creditsLines = CreditsTextReader.read(settings.creditsText());

        try (VideoReader reader = VideoReader.open(settings.inputVideo());
             VideoFileWriter writer = VideoFileWriter.create(settings.outputVideo(), reader.info())) {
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

    /** Écrire dans la vidéo qu'on est en train de lire la détruirait. */
    private static void checkOutputDiffersFromInput(Path input, Path output) throws VideoProcessingException {
        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())) {
            throw new VideoProcessingException(
                    "Le fichier de sortie doit être différent de la vidéo d'origine, sinon elle serait écrasée.");
        }
    }
}
