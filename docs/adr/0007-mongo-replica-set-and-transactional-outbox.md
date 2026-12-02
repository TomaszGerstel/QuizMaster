# MongoDB runs as a replica set so state changes and outbox events commit together

Notifications drive the product: Admin Link emails, results, "awaiting Review" notices, and Survey response alerts. The existing outbox wrote the event separately from the state change, so an event could be lost or emitted for a change that never happened. MongoDB ran standalone, which rules out multi-document transactions. We run MongoDB as a replica set, with a single node being enough, and write each aggregate change and its outbox event in one transaction. We keep our own outbox rather than adopting a framework, and fix the rest of its flaws: an atomic claim (`findAndModify`), batch processing, recovery of events stuck in PROCESSING, and idempotent handlers. There is no message broker at this scale.

## Considered Options

- Outbox embedded in each aggregate document (atomic without transactions): rejected, because the dispatcher would have to scan several collections and outbox mechanics would leak into the domain.
- Spring Modulith's event publication registry: viable on top of this decision. It is postponed and may come together with module-boundary verification.

## Consequences

- Every environment runs the image from `docker/mongo` (based on `mongo:8.2`) instead of the plain `mongo` image. It starts `mongod --replSet rs0` with an internally generated keyfile, which authentication on a replica set requires. Its healthcheck runs `rs.initiate()` idempotently and is healthy only when the member is PRIMARY, which works both for plain `docker run` (local) and for Docker Compose (Dokploy). The advertised member host (`MONGO_REPLICA_HOST`) must resolve from the backend. Locally, the `dev` profile uses `directConnection=true` instead.
- Converting an existing standalone data volume is done in place on first start; data and users are kept.
- Integration tests that need transactions use either Testcontainers' `MongoDBContainer` (a replica set, no auth) or the `docker/mongo` image itself (`MongoReplicaSetTest`).
