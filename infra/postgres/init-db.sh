#!/bin/sh
# Crée un compte et une base par service. Exécuté une seule fois, au premier démarrage de Postgres.
set -e

creer_base() {
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -v nom="$1" -v mdp="$2" <<'SQL'
CREATE USER :"nom" WITH PASSWORD :'mdp';
CREATE DATABASE :"nom" OWNER :"nom";
SQL
}

creer_base keycloak "$KEYCLOAK_DB_PASSWORD"
creer_base troc     "$TROC_DB_PASSWORD"
creer_base notif    "$NOTIF_DB_PASSWORD"