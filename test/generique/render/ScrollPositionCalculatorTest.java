package generique.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Scénario de référence, choisi pour des calculs faciles à vérifier de tête :
 * image de 360 px, générique de 640 px, vitesse 100 px/s
 * → distance 360 + 640 = 1000 px → défilement de 10 s.
 */
@DisplayName("ScrollPositionCalculator")
class ScrollPositionCalculatorTest {

    private static final int FRAME_HEIGHT = 360;
    private static final int CREDITS_HEIGHT = 640;
    private static final double SPEED = 100;
    private static final double PRECISION = 1e-9;

    @Nested
    @DisplayName("Vidéo assez longue (30 s)")
    class LongVideo {

        private final ScrollPositionCalculator calculator =
                new ScrollPositionCalculator(FRAME_HEIGHT, CREDITS_HEIGHT, 30, SPEED);

        @Test
        @DisplayName("le défilement dure (360 + 640) / 100 = 10 s")
        void scrollDurationIsDistanceOverSpeed() {
            assertEquals(10, calculator.scrollDurationSeconds(), PRECISION);
        }

        @Test
        @DisplayName("le générique démarre à 30 − 10 = 20 s pour finir pile à la fin")
        void startsSoThatItEndsWithTheVideo() {
            assertEquals(20, calculator.startTimeSeconds(), PRECISION);
            assertFalse(calculator.isCutShort());
        }

        @ParameterizedTest(name = "à t = {0} s, le haut du générique est à y = {1}")
        @DisplayName("la position suit le temps")
        @CsvSource({
                " 0,   360",   // avant le départ : attend sous l'image
                "20,   360",   // départ : tout juste sous l'image
                "21,   260",   // 1 s plus tard : monté de 100 px
                "23.6,   0",   // le haut atteint le haut de l'image
                "25,  -140",   // milieu du défilement
                "30,  -640",   // fin de la vidéo : juste sorti par le haut
                "99,  -640"    // au-delà : reste au-dessus, ne repart pas
        })
        void topPositionFollowsTime(double time, double expectedTop) {
            assertEquals(expectedTop, calculator.creditsTopAt(time), PRECISION);
        }

        @ParameterizedTest(name = "à t = {0} s, visible = {1}")
        @DisplayName("la visibilité correspond à la position")
        @CsvSource({
                "10,    false",  // pas encore parti
                "20,    false",  // haut pile sur le bord bas : 0 pixel visible
                "20.01, true",   // première rangée de pixels visible
                "25,    true",
                "29.99, true",   // dernière rangée de pixels encore visible
                "30,    false"   // sorti
        })
        void visibilityMatchesPosition(double time, boolean expectedVisible) {
            assertEquals(expectedVisible, calculator.isVisibleAt(time));
        }
    }

    @Nested
    @DisplayName("Vidéo trop courte (5 s)")
    class ShortVideo {

        private final ScrollPositionCalculator calculator =
                new ScrollPositionCalculator(FRAME_HEIGHT, CREDITS_HEIGHT, 5, SPEED);

        @Test
        @DisplayName("le générique démarre dès le début et est signalé comme coupé")
        void startsAtZeroAndIsCutShort() {
            assertEquals(0, calculator.startTimeSeconds(), PRECISION);
            assertTrue(calculator.isCutShort());
        }

        @Test
        @DisplayName("à la fin de la vidéo, le générique est encore visible (coupé)")
        void stillVisibleWhenVideoEnds() {
            assertEquals(-140, calculator.creditsTopAt(5), PRECISION);
            assertTrue(calculator.isVisibleAt(5));
        }
    }

    @Test
    @DisplayName("une vidéo de durée exactement égale au défilement n'est pas coupée")
    void exactDurationIsNotCutShort() {
        ScrollPositionCalculator calculator = new ScrollPositionCalculator(FRAME_HEIGHT, CREDITS_HEIGHT, 10, SPEED);

        assertEquals(0, calculator.startTimeSeconds(), PRECISION);
        assertFalse(calculator.isCutShort());
    }

    @ParameterizedTest(name = "refuse hauteur image={0}, hauteur générique={1}, durée={2}, vitesse={3}")
    @CsvSource({
            "  0, 640, 30, 100",
            "360,   0, 30, 100",
            "360, 640,  0, 100",
            "360, 640, 30,   0",
            "360, 640, 30, -50"
    })
    @DisplayName("refuse les valeurs nulles ou négatives")
    void rejectsNonPositiveValues(int frameHeight, int creditsHeight, double duration, double speed) {
        assertThrows(IllegalArgumentException.class,
                () -> new ScrollPositionCalculator(frameHeight, creditsHeight, duration, speed));
    }
}
