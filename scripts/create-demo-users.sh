#!/usr/bin/env bash
# Crée les comptes de démo dans le realm petitemaison. Les mots de passe sont lus dans .env.
set -euo pipefail
cd "$(dirname "$0")/.."
source .env
export MSYS_NO_PATHCONV=1   # Git Bash : ne pas transformer les chemins Linux

kc() { docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh "$@"; }

kc config credentials --server http://localhost:8080/auth --realm master \
  --user admin --password "$KEYCLOAK_ADMIN_PASSWORD"

creer() { # identifiant prénom nom rôle mot_de_passe
  kc create users -r petitemaison -s username="$1" -s firstName="$2" -s lastName="$3" \
    -s email="$1@demo.local" -s emailVerified=true -s enabled=true 2>/dev/null \
    || echo "  $1 existe déjà"
  kc set-password -r petitemaison --username "$1" --new-password "$5"
  kc add-roles -r petitemaison --uusername "$1" --rolename "$4"
  echo "  $1 ($4) prêt"
}

creer nourchene Nourchene Demo membre     "$DEMO_MEMBRE_PASSWORD"
creer alice     Alice     Demo membre     "$DEMO_MEMBRE_PASSWORD"
creer lilia     Lilia     Demo membre     "$DEMO_MEMBRE_PASSWORD"
creer emilie    Emilie    Demo moderateur "$DEMO_MODERATEUR_PASSWORD"