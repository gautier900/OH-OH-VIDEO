package generique.render;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.List;

import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfInt;

/**
 * Conversion d'une image Java2D ({@link BufferedImage}) vers une image OpenCV ({@link Mat}).
 * <p>
 * Même principe que {@code matToBufferedImage} du squelette fourni (copie directe
 * des octets), mais dans l'autre sens et avec un canal de transparence.
 */
public final class MatConverter {

    /**
     * Pour chaque pixel, Java range les octets dans l'ordre A, B, G, R
     * alors qu'OpenCV attend B, G, R, A. Paires (canal source, canal destination) :
     * A(0)→3, B(1)→0, G(2)→1, R(3)→2.
     * <p>
     * Simple tableau et pas MatOfInt : une Mat créée dans une constante statique
     * le serait avant le chargement de la librairie native OpenCV, et planterait.
     */
    private static final int[] ABGR_TO_BGRA = {0, 3, 1, 0, 2, 1, 3, 2};

    private MatConverter() {
        // Classe utilitaire : pas d'instance.
    }

    /**
     * @param image une image de type {@link BufferedImage#TYPE_4BYTE_ABGR}
     * @return une Mat 4 canaux (CV_8UC4) dans l'ordre BGRA
     */
    public static Mat fromAbgrImage(BufferedImage image) {
        if (image.getType() != BufferedImage.TYPE_4BYTE_ABGR) {
            throw new IllegalArgumentException("Type d'image attendu : TYPE_4BYTE_ABGR, reçu : " + image.getType());
        }
        byte[] pixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();

        Mat abgr = new Mat(image.getHeight(), image.getWidth(), CvType.CV_8UC4);
        abgr.put(0, 0, pixels);

        Mat bgra = new Mat(image.getHeight(), image.getWidth(), CvType.CV_8UC4);
        Core.mixChannels(List.of(abgr), List.of(bgra), new MatOfInt(ABGR_TO_BGRA));
        abgr.release();
        return bgra;
    }
}
