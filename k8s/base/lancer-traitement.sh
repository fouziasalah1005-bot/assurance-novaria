#!/bin/sh
# Lancé par les CronJobs de quittance-cronjobs.yaml : demande un traitement à quittance-service, puis attend sa fin.
#
# Le Service Kubernetes choisit un pod pour chaque appel : aucun appel ne dépend du pod qui exécute le batch.
# Code de sortie 0 : traitement terminé. 1 : échec, Kubernetes relance le script et le batch reprend au dernier lot validé.
#
# Usage : lancer-traitement.sh generations|relances
set -eu

URL="${QUITTANCE_SERVICE_URL:-http://quittance-service:8083}/api/v1/traitements"
PAUSE="${PAUSE_SECONDES:-10}"

appeler() {
  wget -q -T 15 -O - --header "X-Gateway-Secret: $PASSERELLE_SECRET" --header "X-User-Id: cronjob" \
    --header "X-User-Role: gestionnaire" "$@"
}

# Refus (traitement déjà en cours pour une autre période) ou service indisponible : on réessaie.
# activeDeadlineSeconds, dans le CronJob, limite la durée totale.
until reponse=$(appeler --post-data "" "$URL/$1"); do
  echo "Lancement refusé ou service indisponible, nouvel essai dans $PAUSE s"
  sleep "$PAUSE"
done
execution=$(echo "$reponse" | sed 's/.*"execution":\([0-9]*\).*/\1/')
echo "Traitement $1 : exécution $execution"

while true; do
  case "$reponse" in
    *'"TERMINE"'*) echo "Terminé : $reponse"; exit 0 ;;
    *'"EN_ECHEC"'*) echo "Échec : $reponse"; exit 1 ;;
  esac
  sleep "$PAUSE"
  # Un appel sans réponse (pod remplacé, par exemple) n'arrête pas le suivi
  reponse=$(appeler "$URL/$execution") || echo "Suivi momentanément indisponible"
done
