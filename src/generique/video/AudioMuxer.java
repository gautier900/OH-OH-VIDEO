package generique.video;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import generique.exception.VideoProcessingException;

/**
 * Recopie la bande son d'une vidéo dans une autre, grâce à l'outil externe ffmpeg.
 * <p>
 * OpenCV ne sait traiter que les images : la vidéo qu'il produit est muette.
 * ffmpeg assemble ensuite les images de cette vidéo et le son de la vidéo d'origine,
 * sans réencoder ni l'un ni l'autre (commande de l'annexe ffmpeg du sujet).
 */
public final class AudioMuxer {

    /** Nom du programme, cherché dans le PATH du système. */
    private static final String FFMPEG = "ffmpeg";

    /**
     * Vérifie que ffmpeg peut être lancé, en lui demandant sa version (quasi instantané).
     * À appeler AVANT un long traitement, pour ne pas découvrir l'absence de ffmpeg
     * après plusieurs minutes de calcul.
     *
     * @throws VideoProcessingException si ffmpeg est introuvable
     */
    public void checkFfmpegAvailable() throws VideoProcessingException {
        Process ffmpeg = start(List.of(FFMPEG, "-version"));
        readAllOutput(ffmpeg);
        waitForEnd(ffmpeg);
    }

    /**
     * Crée {@code output} avec les images de {@code silentVideo} et le son de {@code audioSource}.
     * Si {@code audioSource} n'a pas de piste audio, {@code output} est simplement une copie
     * de {@code silentVideo} : ce n'est pas une erreur.
     *
     * @throws VideoProcessingException si ffmpeg est introuvable ou échoue
     */
    public void copyAudio(Path silentVideo, Path audioSource, Path output) throws VideoProcessingException {
        Process ffmpeg = start(buildCommand(silentVideo, audioSource, output));
        String ffmpegMessages = readAllOutput(ffmpeg);
        int exitCode = waitForEnd(ffmpeg);

        if (exitCode != 0) {
            throw new VideoProcessingException("La bande son n'a pas pu être ajoutée à la vidéo.\n"
                    + "Message de ffmpeg : " + lastLine(ffmpegMessages));
        }
    }

    /**
     * Chaque argument est un élément séparé de la liste : aucun shell n'interprète la commande,
     * donc les espaces et accents des chemins ne posent aucun problème.
     * Les chemins sont absolus : un nom de fichier commençant par « - » ne peut pas
     * être pris pour une option de ffmpeg.
     */
    private static List<String> buildCommand(Path silentVideo, Path audioSource, Path output) {
        return List.of(FFMPEG,
                "-nostdin",               // ne jamais attendre de saisie au clavier
                "-loglevel", "error",     // n'afficher que les erreurs
                "-y",                     // remplacer le fichier de sortie s'il existe
                "-i", silentVideo.toAbsolutePath().toString(),   // entrée 0 : les images
                "-i", audioSource.toAbsolutePath().toString(),   // entrée 1 : le son
                "-map", "0:v:0",          // flux vidéo de l'entrée 0
                "-map", "1:a?",           // son de l'entrée 1, s'il existe (le « ? »)
                "-c:v", "copy",           // copie sans réencodage
                "-c:a", "copy",
                "-shortest",              // s'arrêter à la fin du flux le plus court
                output.toAbsolutePath().toString());
    }

    private static Process start(List<String> command) throws VideoProcessingException {
        try {
            return new ProcessBuilder(command)
                    .redirectErrorStream(true) // messages d'erreur et sortie normale dans un seul flux
                    .start();
        } catch (IOException e) {
            throw new VideoProcessingException("Le programme ffmpeg est introuvable : il est nécessaire pour "
                    + "conserver la bande son.\nInstallez ffmpeg, ou décochez l'option de conservation du son.", e);
        }
    }

    /**
     * Il faut lire ce qu'écrit ffmpeg AVANT d'attendre sa fin : si personne ne le lit,
     * le tampon du système se remplit et ffmpeg reste bloqué indéfiniment.
     */
    private static String readAllOutput(Process process) throws VideoProcessingException {
        try {
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            process.destroy();
            throw new VideoProcessingException("Erreur de communication avec ffmpeg.", e);
        }
    }

    private static int waitForEnd(Process process) throws VideoProcessingException {
        try {
            return process.waitFor();
        } catch (InterruptedException e) {
            process.destroy();
            Thread.currentThread().interrupt(); // on rétablit le signal pour l'appelant
            throw new VideoProcessingException("L'ajout de la bande son a été interrompu.", e);
        }
    }

    private static String lastLine(String text) {
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return "(aucun détail)";
        }
        return trimmed.substring(trimmed.lastIndexOf('\n') + 1);
    }
}
