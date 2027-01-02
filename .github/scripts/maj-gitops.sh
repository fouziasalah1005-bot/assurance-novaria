#!/bin/sh
# Lancé par la CD après le push des images : enregistre leur tag sur la branche surveillée par Argo CD.
# La branche reçoit le contenu exact du commit livré, puis le tag : un commit par livraison, sans conflit possible.
# Revenir en arrière : git revert du commit de livraison sur cette branche, Argo CD redéploie l'ancienne version.
#
# Usage : maj-gitops.sh sha-<commit>
set -eu

TAG="$1"
BRANCHE=gitops/integration
FICHIER=k8s/overlays/integration/kustomization.yaml
SOURCE="$(git rev-parse HEAD)"

git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"

if git fetch origin "$BRANCHE"; then
  git checkout -B "$BRANCHE" FETCH_HEAD
else
  git checkout -B "$BRANCHE"   # première livraison
fi
git read-tree -u --reset "$SOURCE"

sed -i -E "s/newTag: [^ }]+/newTag: $TAG/" "$FICHIER"

# L'adresse de développement devient l'adresse publique (Ingress, CORS de Kong, jetons et redirections Keycloak)
if [ -n "${HOTE:-}" ]; then
  grep -rl "iard\.localhost" k8s/base k8s/dependances k8s/overlays/integration infra/kong infra/keycloak \
    | xargs sed -i -e "s#http://iard\.localhost#https://$HOTE#g" -e "s#http://indemnia\.iard\.localhost#https://indemnia.$HOTE#g" -e "s#iard\.localhost#$HOTE#g"
fi

git add -A k8s infra
if git diff --cached --quiet; then
  echo "Déjà à jour : $TAG"
  exit 0
fi
git commit -m "deploy(integration): $TAG"
git push origin "$BRANCHE"
