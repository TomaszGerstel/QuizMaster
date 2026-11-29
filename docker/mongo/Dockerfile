# MongoDB as a single-node replica set with keyfile authentication (ADR-0007, ticket 01).
#
# - mongo-replica-entrypoint.sh creates the keyfile (if missing) and starts mongod with --replSet/--keyFile;
#   the official entrypoint still creates the root user from MONGO_INITDB_ROOT_USERNAME/PASSWORD on first start.
# - mongo-replica-healthcheck.sh initiates the replica set idempotently and reports healthy only when PRIMARY.
#
# Environment:
#   MONGO_INITDB_ROOT_USERNAME / MONGO_INITDB_ROOT_PASSWORD  required (also used by the healthcheck)
#   MONGO_REPLICA_HOST   host:port the replica set member advertises; must be resolvable by clients that connect
#                        with replicaSet=rs0 (default localhost:27017)
#   MONGO_REPLICA_SET    replica set name (default rs0)
FROM mongo:8.2

COPY mongo-replica-entrypoint.sh mongo-replica-healthcheck.sh /usr/local/bin/

# Strip CR in case the scripts were checked out with CRLF line endings on Windows.
RUN sed -i 's/\r$//' /usr/local/bin/mongo-replica-entrypoint.sh /usr/local/bin/mongo-replica-healthcheck.sh \
    && chmod 755 /usr/local/bin/mongo-replica-entrypoint.sh /usr/local/bin/mongo-replica-healthcheck.sh

ENV MONGO_REPLICA_SET=rs0 \
    MONGO_REPLICA_HOST=localhost:27017 \
    MONGO_KEYFILE=/data/configdb/mongo-keyfile

HEALTHCHECK --interval=5s --timeout=10s --start-period=30s --retries=12 \
    CMD ["/usr/local/bin/mongo-replica-healthcheck.sh"]

ENTRYPOINT ["/usr/local/bin/mongo-replica-entrypoint.sh"]
CMD ["mongod", "--bind_ip_all"]
