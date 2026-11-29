#!/bin/bash
# Docker healthcheck: initiates the single-node replica set if needed (idempotent) and succeeds only when this
# member is the writable PRIMARY. Safe to run any number of times.
set -euo pipefail

replica_set="${MONGO_REPLICA_SET:-rs0}"
member_host="${MONGO_REPLICA_HOST:-localhost:27017}"

export MONGOSH_RS_NAME="$replica_set"
export MONGOSH_RS_HOST="$member_host"

exec mongosh --quiet --host 127.0.0.1 --port 27017 \
    --username "${MONGO_INITDB_ROOT_USERNAME}" \
    --password "${MONGO_INITDB_ROOT_PASSWORD}" \
    --authenticationDatabase admin \
    --eval '
        try {
            const status = rs.status();
        } catch (e) {
            if (e.codeName !== "NotYetInitialized") { throw e; }
            rs.initiate({ _id: process.env.MONGOSH_RS_NAME, members: [{ _id: 0, host: process.env.MONGOSH_RS_HOST }] });
        }
        quit(db.hello().isWritablePrimary ? 0 : 1);
    '
