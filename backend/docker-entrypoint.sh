#!/bin/sh
set -e

# Sem JWT_SECRET informado, gera um na primeira inicialização e o guarda no volume,
# para que os logins continuem válidos entre reinícios do container.
if [ -z "$JWT_SECRET" ]; then
    ARQUIVO=/app/data/jwt-secret
    if [ ! -s "$ARQUIVO" ]; then
        tr -dc 'a-f0-9' < /dev/urandom | head -c 128 > "$ARQUIVO"
        chmod 600 "$ARQUIVO"
    fi
    JWT_SECRET=$(cat "$ARQUIVO")
    export JWT_SECRET
fi

exec java $JAVA_OPTS -jar /app/patrium-api.jar "$@"
