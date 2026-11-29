#!/bin/bash
# Prepares the keyfile and starts mongod as a member of a single-node replica set,
# delegating everything else (root user creation, init scripts, dropping privileges) to the official entrypoint.
set -euo pipefail

keyfile="${MONGO_KEYFILE:-/data/configdb/mongo-keyfile}"
replica_set="${MONGO_REPLICA_SET:-rs0}"

if [ ! -s "$keyfile" ]; then
    # A replica set with authentication requires a keyfile for internal authentication.
    # With a single member it only has to be stable for the lifetime of the container, so it is generated here.
    mkdir -p "$(dirname "$keyfile")"
    head -c 756 /dev/urandom | base64 -w 0 > "$keyfile"
fi
chown mongodb:mongodb "$keyfile"
chmod 400 "$keyfile"

if [ "${1:-}" = "mongod" ]; then
    shift
    set -- mongod --replSet "$replica_set" --keyFile "$keyfile" "$@"
fi

exec /usr/local/bin/docker-entrypoint.sh "$@"
