#!/usr/bin/env bash
# Tests d'acceptation de back-troc (US1, US2, US5), à travers nginx et Keycloak.
set -uo pipefail
cd "$(dirname "$0")/.."
source .env
BASE=https://localhost
ECHECS=0

# Demande un jeton à Keycloak pour un utilisateur
jeton() {
  curl -k -s -X POST "$BASE/auth/realms/petitemaison/protocol/openid-connect/token" \
    -d client_id=pme-tests -d grant_type=password -d username="$1" -d "password=$2" \
    | sed -E 's/.*"access_token":"([^"]+)".*/\1/'
}

# Compare le résultat attendu au résultat obtenu
verifier() { # description attendu obtenu
  if [ "$2" = "$3" ]; then
    echo "  OK     $1 ($3)"
  else
    echo "  ECHEC  $1 : attendu $2, obtenu $3"
    ECHECS=$((ECHECS + 1))
  fi
}

ALICE=$(jeton alice "$DEMO_MEMBRE_PASSWORD")
EMILIE=$(jeton emilie "$DEMO_MODERATEUR_PASSWORD")

echo "Tests d'acceptation back-troc"

code=$(curl -k -s -o /dev/null -w "%{http_code}" "$BASE/api/troc/annonces")
verifier "Sans jeton, accès refusé" 401 "$code"

reponse=$(curl -k -s -w "\n%{http_code}" -X POST "$BASE/api/troc/annonces" \
  -H "Authorization: Bearer $ALICE" -H "Content-Type: application/json" \
  -d '{"titre":"Figurine Freddy","description":"Echange contre une figurine de Jason","categorie":"FIGURINE","type":"ECHANGE"}')
code=$(echo "$reponse" | tail -n1)
id=$(echo "$reponse" | head -n1 | sed -E 's/.*"id":([0-9]+).*/\1/')
verifier "US1 : alice publie une annonce" 201 "$code"

code=$(curl -k -s -o /dev/null -w "%{http_code}" -X POST "$BASE/api/troc/annonces" \
  -H "Authorization: Bearer $ALICE" -H "Content-Type: application/json" \
  -d '{"titre":"","description":"x","categorie":"FIGURINE","type":"DON"}')
verifier "US1 : titre vide refusé" 400 "$code"

code=$(curl -k -s -o /dev/null -w "%{http_code}" "$BASE/api/troc/annonces" -H "Authorization: Bearer $ALICE")
verifier "US2 : alice consulte les annonces" 200 "$code"

code=$(curl -k -s -o /dev/null -w "%{http_code}" -X PATCH "$BASE/api/troc/annonces/$id/masquer" -H "Authorization: Bearer $ALICE")
verifier "US5 : un membre ne peut pas masquer" 403 "$code"

code=$(curl -k -s -o /dev/null -w "%{http_code}" -X PATCH "$BASE/api/troc/annonces/$id/masquer" -H "Authorization: Bearer $EMILIE")
verifier "US5 : la modératrice masque l'annonce" 204 "$code"

if curl -k -s "$BASE/api/troc/annonces" -H "Authorization: Bearer $ALICE" | grep -q "\"id\":$id,"; then
  etat="presente"
else
  etat="absente"
fi
verifier "US2 : l'annonce masquée n'est plus listée" absente "$etat"

echo
if [ "$ECHECS" -eq 0 ]; then
  echo "Tous les critères d'acceptation sont validés."
else
  echo "$ECHECS critère(s) en échec."
  exit 1
fi