package generique.render;

/**
 * Calcule où se trouve le générique à un instant donné. Pur calcul : ni OpenCV, ni fichier,
 * ce qui le rend facile à tester.
 * <p>
 * Repère : l'axe vertical part du haut de l'image (y = 0) et descend.
 * On suit la position du HAUT du générique :
 * <ul>
 *   <li>au début, le générique est juste sous l'image : haut à y = hauteur de l'image ;</li>
 *   <li>à la fin, il est juste au-dessus : haut à y = − hauteur du générique.</li>
 * </ul>
 * Distance totale parcourue = hauteur de l'image + hauteur du générique.
 * <p>
 * Le générique démarre de façon à ce que sa dernière ligne sorte de l'écran pile
 * à la fin de la vidéo. Si la vidéo est trop courte, il démarre au début de la vidéo
 * et sera coupé avant la fin : voir {@link #isCutShort()}.
 */
public final class ScrollPositionCalculator {

    private final int frameHeight;
    private final int creditsHeight;
    private final double speedPixelsPerSecond;
    private final double startTimeSeconds;
    private final boolean cutShort;

    /**
     * @param frameHeight          hauteur d'une image de la vidéo, en pixels
     * @param creditsHeight        hauteur totale du générique dessiné, en pixels
     * @param videoDurationSeconds durée de la vidéo, en secondes
     * @param speedPixelsPerSecond vitesse de défilement, en pixels par seconde
     */
    public ScrollPositionCalculator(int frameHeight, int creditsHeight,
                                    double videoDurationSeconds, double speedPixelsPerSecond) {
        if (frameHeight <= 0 || creditsHeight <= 0 || videoDurationSeconds <= 0 || speedPixelsPerSecond <= 0) {
            throw new IllegalArgumentException("Toutes les valeurs doivent être positives");
        }
        this.frameHeight = frameHeight;
        this.creditsHeight = creditsHeight;
        this.speedPixelsPerSecond = speedPixelsPerSecond;

        double idealStart = videoDurationSeconds - scrollDurationSeconds();
        this.cutShort = idealStart < 0;
        this.startTimeSeconds = Math.max(0, idealStart);
    }

    /** Temps nécessaire pour que le générique traverse entièrement l'image. */
    public double scrollDurationSeconds() {
        return (frameHeight + creditsHeight) / speedPixelsPerSecond;
    }

    /** Instant où le haut du générique apparaît en bas de l'image. */
    public double startTimeSeconds() {
        return startTimeSeconds;
    }

    /** {@code true} si la vidéo est trop courte : le générique sera coupé avant la fin. */
    public boolean isCutShort() {
        return cutShort;
    }

    /**
     * Ordonnée du haut du générique dans l'image, à l'instant donné.
     * Avant le départ, le générique attend juste sous l'image ; après son passage,
     * il reste juste au-dessus. Dans les deux cas il est invisible.
     */
    public double creditsTopAt(double timeSeconds) {
        double elapsed = Math.max(0, timeSeconds - startTimeSeconds);
        double top = frameHeight - speedPixelsPerSecond * elapsed;
        return Math.max(top, -creditsHeight);
    }

    /** {@code true} si au moins une rangée de pixels du générique est dans l'image. */
    public boolean isVisibleAt(double timeSeconds) {
        double top = creditsTopAt(timeSeconds);
        return top < frameHeight && top + creditsHeight > 0;
    }
}
