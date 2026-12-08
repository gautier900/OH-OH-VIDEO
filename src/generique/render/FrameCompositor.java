package generique.render;

import java.util.ArrayList;
import java.util.List;

import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;

/**
 * Superpose une image transparente (BGRA) sur une image de la vidéo (BGR),
 * en tenant compte de la transparence de chaque pixel.
 */
public final class FrameCompositor {

    private static final double MAX_CHANNEL_VALUE = 255.0;
    private static final int ALPHA_CHANNEL = 3;

    private FrameCompositor() {
        // Classe utilitaire : pas d'instance.
    }

    /**
     * Pose {@code overlay} sur {@code frame}, son bord haut à l'ordonnée {@code top}.
     * Seule la partie de l'overlay qui tombe dans l'image est traitée ; {@code top}
     * peut donc être négatif (overlay qui dépasse par le haut) ou plus grand que l'image.
     *
     * @param frame   image de la vidéo (CV_8UC3), modifiée sur place
     * @param overlay image transparente (CV_8UC4) de même largeur que {@code frame}
     * @param top     ordonnée, dans {@code frame}, du haut de {@code overlay}
     */
    public static void overlay(Mat frame, Mat overlay, int top) {
        if (frame.cols() != overlay.cols()) {
            throw new IllegalArgumentException("L'overlay doit avoir la largeur de l'image : "
                    + overlay.cols() + " au lieu de " + frame.cols());
        }
        int firstRow = Math.max(0, top);
        int endRow = Math.min(frame.rows(), top + overlay.rows());
        if (firstRow >= endRow) {
            return; // aucune rangée commune : rien à dessiner
        }
        // submat ne copie rien : ce sont des « fenêtres » sur les pixels d'origine.
        Mat frameZone = frame.submat(firstRow, endRow, 0, frame.cols());
        Mat overlayZone = overlay.submat(firstRow - top, endRow - top, 0, overlay.cols());
        blend(frameZone, overlayZone);
        frameZone.release();
        overlayZone.release();
    }

    /**
     * Mélange pixel par pixel : résultat = fond + (couleur − fond) × alpha.
     * <ul>
     *   <li>alpha = 0 (transparent) → on garde le fond ;</li>
     *   <li>alpha = 1 (opaque) → on prend la couleur de l'overlay ;</li>
     *   <li>entre les deux → mélange (bords lissés des lettres, ombre semi-transparente).</li>
     * </ul>
     * Calcul en nombres à virgule (CV_32F) pour ne pas perdre de précision ni déborder de 0..255.
     */
    private static void blend(Mat background, Mat overlay) {
        List<Mat> channels = new ArrayList<>();
        Core.split(overlay, channels);
        Mat alpha = channels.get(ALPHA_CHANNEL);

        Mat color = new Mat();
        Core.merge(channels.subList(0, ALPHA_CHANNEL), color);
        Mat alpha3 = new Mat();
        Core.merge(List.of(alpha, alpha, alpha), alpha3); // même alpha pour B, G et R

        Mat backgroundF = new Mat();
        Mat colorF = new Mat();
        Mat alphaF = new Mat();
        background.convertTo(backgroundF, CvType.CV_32FC3);
        color.convertTo(colorF, CvType.CV_32FC3);
        alpha3.convertTo(alphaF, CvType.CV_32FC3, 1 / MAX_CHANNEL_VALUE); // 0..255 → 0..1

        Core.subtract(colorF, backgroundF, colorF);   // couleur − fond
        Core.multiply(colorF, alphaF, colorF);         // × alpha
        Core.add(backgroundF, colorF, backgroundF);    // fond + ...
        backgroundF.convertTo(background, CvType.CV_8UC3); // écrit directement dans l'image

        releaseAll(channels);
        releaseAll(List.of(color, alpha3, backgroundF, colorF, alphaF));
    }

    /**
     * Les Mat occupent de la mémoire native, hors du ramasse-miettes Java :
     * on la libère tout de suite, sinon elle s'accumule à chaque image traitée.
     */
    private static void releaseAll(List<Mat> mats) {
        for (Mat mat : mats) {
            mat.release();
        }
    }
}
