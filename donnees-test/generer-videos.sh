#!/usr/bin/env bash
# Génère les vidéos de test du projet avec ffmpeg (commandes inspirées de l'annexe du sujet).
# Usage : ./donnees-test/generer-videos.sh   (depuis n'importe quel dossier)

set -euo pipefail

if ! command -v ffmpeg > /dev/null; then
    echo "Erreur : ffmpeg est introuvable. Installez-le (sudo apt install ffmpeg)." >&2
    exit 1
fi

# Les vidéos sont créées à côté de ce script, quel que soit le dossier courant.
cd "$(dirname "$0")"

readonly TAILLE="640x360"
readonly IMAGES_PAR_SECONDE=25
readonly MIRE="testsrc2=size=${TAILLE}:rate=${IMAGES_PAR_SECONDE}"
readonly SON_440HZ="sine=frequency=440:sample_rate=44100"

# 1. Vidéo courte SANS piste audio (commande exacte de l'annexe).
#    Sert au test « vidéo sans son » et au cas « vidéo trop courte pour le générique ».
ffmpeg -loglevel error -y -f lavfi -i "$MIRE" -t 5 test.mp4

# 2. Vidéo courte AVEC piste audio (commande exacte de l'annexe).
ffmpeg -loglevel error -y -f lavfi -i "$MIRE" -f lavfi -i "$SON_440HZ" -t 5 \
    -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest test-audio.mp4

# 3. Vidéo plus longue AVEC son : 5 s ne suffisent pas pour voir défiler un vrai générique.
ffmpeg -loglevel error -y -f lavfi -i "$MIRE" -f lavfi -i "$SON_440HZ" -t 30 \
    -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest test-long-audio.mp4

echo "Vidéos générées dans $(pwd) :"
ls -lh ./*.mp4
