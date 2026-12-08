package generique.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.opencv.core.Mat;

/**
 * Dessine TOUT le générique, une seule fois, dans une grande image transparente
 * aussi large que la vidéo.
 * <p>
 * Pendant le traitement, on n'aura plus qu'à découper la bonne tranche de cette
 * image pour chaque frame : c'est bien plus rapide que redessiner le texte
 * des centaines de fois.
 * <p>
 * Le dessin utilise Java2D plutôt que {@code Imgproc.putText} d'OpenCV : texte lissé,
 * vraies polices, accents. Et contrairement à {@code snapshot()} de JavaFX,
 * Java2D fonctionne dans n'importe quel thread.
 */
public final class CreditsRenderer {

    private static final String FONT_FAMILY = Font.SANS_SERIF;
    private static final Color TEXT_COLOR = Color.WHITE;
    /** Ombre noire semi-transparente : garde le texte lisible même sur un fond clair. */
    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 180);
    /** Décalage de l'ombre = taille de police / 16 (2 px pour une police de 32 px). */
    private static final int SHADOW_OFFSET_DIVISOR = 16;
    /** Marge laissée de chaque côté, en proportion de la largeur de l'image. */
    private static final double SIDE_MARGIN_RATIO = 0.05;
    private static final String WORD_SEPARATOR = " ";

    private final Font font;
    private final int imageWidth;
    private final int shadowOffset;

    /**
     * @param fontSizePixels taille de police ; en Java2D, 1 point = 1 pixel
     * @param imageWidth     largeur de la vidéo, en pixels
     */
    public CreditsRenderer(int fontSizePixels, int imageWidth) {
        if (fontSizePixels <= 0 || imageWidth <= 0) {
            throw new IllegalArgumentException("Taille de police et largeur doivent être positives");
        }
        this.font = new Font(FONT_FAMILY, Font.BOLD, fontSizePixels);
        this.imageWidth = imageWidth;
        this.shadowOffset = Math.max(1, fontSizePixels / SHADOW_OFFSET_DIVISOR);
    }

    /**
     * @param lines lignes du générique (les lignes vides servent d'espacement)
     * @return une Mat BGRA : texte opaque, fond totalement transparent
     */
    public Mat render(List<String> lines) {
        FontMetrics metrics = measureFont();
        List<String> wrappedLines = wrapAll(lines, metrics);
        BufferedImage image = drawLines(wrappedLines, metrics);
        return MatConverter.fromAbgrImage(image);
    }

    /**
     * Les dimensions du texte dépendent des réglages de rendu : on les mesure donc
     * avec exactement les mêmes réglages que pour le dessin final.
     */
    private FontMetrics measureFont() {
        Graphics2D graphics = createGraphics(new BufferedImage(1, 1, BufferedImage.TYPE_4BYTE_ABGR));
        FontMetrics metrics = graphics.getFontMetrics();
        graphics.dispose();
        return metrics;
    }

    private BufferedImage drawLines(List<String> lines, FontMetrics metrics) {
        int lineHeight = metrics.getHeight();
        BufferedImage image = new BufferedImage(imageWidth, lines.size() * lineHeight,
                BufferedImage.TYPE_4BYTE_ABGR);
        Graphics2D graphics = createGraphics(image);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int x = (imageWidth - metrics.stringWidth(line)) / 2;
            int baseline = i * lineHeight + metrics.getAscent();
            drawTextWithShadow(graphics, line, x, baseline);
        }
        graphics.dispose();
        return image;
    }

    private void drawTextWithShadow(Graphics2D graphics, String text, int x, int baseline) {
        graphics.setColor(SHADOW_COLOR);
        graphics.drawString(text, x + shadowOffset, baseline + shadowOffset);
        graphics.setColor(TEXT_COLOR);
        graphics.drawString(text, x, baseline);
    }

    /** Un fond neuf de BufferedImage ABGR est entièrement transparent : rien à effacer. */
    private Graphics2D createGraphics(BufferedImage image) {
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setFont(font);
        return graphics;
    }

    private List<String> wrapAll(List<String> lines, FontMetrics metrics) {
        int maxTextWidth = (int) (imageWidth * (1 - 2 * SIDE_MARGIN_RATIO));
        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            wrapped.addAll(wrapLine(line, metrics, maxTextWidth));
        }
        return wrapped;
    }

    /**
     * Coupe une ligne trop large en plusieurs lignes, entre deux mots.
     * Algorithme « glouton » : on remplit chaque ligne avec autant de mots que possible.
     * Un mot seul plus large que l'image reste tel quel (il sera rogné sur les bords).
     */
    private static List<String> wrapLine(String line, FontMetrics metrics, int maxTextWidth) {
        if (metrics.stringWidth(line) <= maxTextWidth) {
            return List.of(line);
        }
        List<String> pieces = new ArrayList<>();
        String current = "";
        for (String word : line.split(WORD_SEPARATOR)) {
            String candidate = current.isEmpty() ? word : current + WORD_SEPARATOR + word;
            if (current.isEmpty() || metrics.stringWidth(candidate) <= maxTextWidth) {
                current = candidate;
            } else {
                pieces.add(current);
                current = word;
            }
        }
        pieces.add(current);
        return pieces;
    }
}
