#!/bin/sh
# Crée la vue de données « Logs IARD » au premier démarrage
until curl -sf http://kibana:5601/api/status > /dev/null; do sleep 3; done
curl -s -X POST http://kibana:5601/api/data_views/data_view -H 'kbn-xsrf: true' -H 'Content-Type: application/json' \
  -d '{"override":true,"data_view":{"id":"iard-logs","title":"iard-logs-*","name":"Logs IARD","timeFieldName":"@timestamp"}}'
