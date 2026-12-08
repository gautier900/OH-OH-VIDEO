package generique.io;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import generique.exception.VideoProcessingException;

/**
 * Lit le fichier texte du générique.
 * <p>
 * Une ligne du fichier = une ligne du générique. Les lignes vides AU MILIEU du texte
 * sont conservées : elles servent à espacer les blocs. Celles du début et de la fin
 * sont retirées, car elles ne feraient qu'ajouter du temps sans rien afficher.
 */
public final class CreditsTextReader {

    /** Marque invisible que certains éditeurs (Bloc-notes de Windows) placent au début des fichiers UTF-8. */
    private static final String UTF8_BYTE_ORDER_MARK = "﻿";

    private CreditsTextReader() {
        // Classe utilitaire : pas d'instance.
    }

    /**
     * @return les lignes du générique, jamais vide, non modifiable
     * @throws VideoProcessingException si le fichier est absent, illisible, pas en UTF-8 ou sans texte
     */
    public static List<String> read(Path textFile) throws VideoProcessingException {
        checkFileIsReadable(textFile);
        List<String> lines = readUtf8Lines(textFile);
        removeByteOrderMark(lines);
        stripTrailingSpaces(lines);
        trimBlankLinesAtBothEnds(lines);

        if (lines.isEmpty()) {
            throw new VideoProcessingException("Le fichier du générique « " + textFile.getFileName()
                    + " » ne contient aucun texte.");
        }
        return List.copyOf(lines);
    }

    private static void checkFileIsReadable(Path textFile) throws VideoProcessingException {
        if (!Files.exists(textFile)) {
            throw new VideoProcessingException("Le fichier du générique est introuvable : " + textFile);
        }
        if (!Files.isRegularFile(textFile)) {
            throw new VideoProcessingException("Ce chemin n'est pas un fichier texte : " + textFile);
        }
        if (!Files.isReadable(textFile)) {
            throw new VideoProcessingException("Le fichier du générique n'est pas accessible en lecture : "
                    + textFile);
        }
    }

    /**
     * On impose l'UTF-8 au lieu de l'encodage par défaut du système : le résultat
     * est ainsi le même sur toutes les machines. Un fichier dans un autre encodage
     * est refusé avec un message clair, plutôt que d'afficher des caractères faux.
     */
    private static List<String> readUtf8Lines(Path textFile) throws VideoProcessingException {
        try {
            return new ArrayList<>(Files.readAllLines(textFile, StandardCharsets.UTF_8));
        } catch (CharacterCodingException e) {
            throw new VideoProcessingException("Le fichier du générique « " + textFile.getFileName()
                    + " » n'est pas encodé en UTF-8. Enregistrez-le en UTF-8 depuis votre éditeur.", e);
        } catch (IOException e) {
            throw new VideoProcessingException("Erreur pendant la lecture du fichier du générique « "
                    + textFile.getFileName() + " ».", e);
        }
    }

    private static void removeByteOrderMark(List<String> lines) {
        if (!lines.isEmpty() && lines.get(0).startsWith(UTF8_BYTE_ORDER_MARK)) {
            lines.set(0, lines.get(0).substring(UTF8_BYTE_ORDER_MARK.length()));
        }
    }

    /** Les espaces en fin de ligne sont invisibles mais fausseraient le centrage du texte. */
    private static void stripTrailingSpaces(List<String> lines) {
        lines.replaceAll(String::stripTrailing);
    }

    private static void trimBlankLinesAtBothEnds(List<String> lines) {
        while (!lines.isEmpty() && lines.get(0).isEmpty()) {
            lines.remove(0);
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
    }
}
