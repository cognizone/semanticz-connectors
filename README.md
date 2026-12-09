# RDF Store Connectors

This repository contains connectors to RDF stores. Its goal is to provide unified API for accessing various back-end 
implementations and to optimize them in future with implementations more optimized towards individual stores.

The project structure is as follows:
- `semanticz-connectors-common` - common utilities and interfaces used by the individual connectors
- `semanticz-connectors-spring` - integration to Spring, allowing to fetch a connector as a Spring bean
- individual connectors in `semanticz-connector-` modules:
  - `semanticz-connector-neptune` - `SparqlService` implementation, `RdfStoreService` implementations
  - `semanticz-connector-fuseki` - `SparqlService`-based implementation
  - `semanticz-connector-graphdb` - `SparqlService`-based implementation  
  - `semanticz-connector-stardog` - `SparqlService`-based implementation  
  - `semanticz-connector-jenamemory` - `SparqlService`-based implementation, `RdfStoreService` implementations  
  - `semanticz-connector-virtuoso` - `SparqlService` implementation, `RdfStoreService` implementations
- `examples` - project exemplifying the usage. 

## Building

```bash
./gradlew clean build
```

### Running tests

1. Unit tests
```bash
./gradlew test
```

2. Integration tests with local triple stores
- Virtuoso (set the properties accordingly)
```bash
./gradlew semanticz-connector-virtuoso:test -Dsemanticz.connector.virtuoso.tests.enabled=true -Dsemanticz.connector.virtuoso.tests.url=http://localhost:8890/sparql-auth -Dsemanticz.connector.virtuoso.tests.username=dba -Dsemanticz.connector.virtuoso.tests.password=dba 
```

- GraphDB (set the properties accordingly - note that the repository must not use any inference and needs to be configured in GraphDB upfront and the user needs to have R/W rights to it)
```bash
./gradlew semanticz-connector-graphdb:test -Dsemanticz.connector.graphdb.tests.enabled=true -Dsemanticz.connector.graphdb.tests.url=http://localhost:7200 -Dsemanticz.connector.graphdb.tests.repository=test -Dsemanticz.connector.graphdb.tests.username=test -Dsemanticz.connector.graphdb.tests.password=test 
```

### SPARQL update transport

GraphDB, Fuseki, and Stardog share a raw UTF-8 POST transport with
`Content-Type: application/sparql-update; charset=UTF-8`, bypassing servlet form
limits. Virtuoso's Jena implementations already send raw SPARQL; its deprecated
Apache implementation now does too. Updates remain intact: transport does not
batch RDF or change blank-node handling.

Shared HTTP tests cover small and >2-MiB updates, Unicode, form metacharacters,
small and large Basic-authentication retries, and 400/401/403/503 responses across
all remote implementations. HTTP errors throw; Jena exposes the server body via
`HttpException.getResponse()`, while the JDK and legacy Apache paths include it
in the exception message. The legacy Apache path previously only logged HTTP errors.

Verified against embedded Fuseki 5.6.0, RDF4J 5.3.2 on Tomcat and Jetty, and all
three Virtuoso implementations on 7.2.16 with Digest authentication. GraphDB itself
and Stardog remain unverified against real servers. Stardog's [HTTP API](https://stardog-union.github.io/http-docs/)
documents raw updates at `POST /{db}/update`. Older versions and proxy limits are
unverified; in-memory connectors do not use HTTP.

Optional local-server tests create temporary repositories or graphs and clean up:

```bash
# RDF4J: large forms fail, raw updates and Unicode round-trip successfully.
SEMANTICZ_TEST_RDF4J_URL=http://localhost:38890/rdf4j-server ./gradlew :semanticz-connector-graphdb:test --rerun --tests '*GraphDBUpdateRdf4jIT'

# Virtuoso: all three implementations; user/password default to dba/dba.
SEMANTICZ_TEST_VIRTUOSO_URL=http://localhost:8890/sparql-auth ./gradlew :semanticz-connector-virtuoso:test --rerun --tests '*VirtuosoUpdateEndpointIT'
```

Override Virtuoso credentials with `SEMANTICZ_TEST_VIRTUOSO_USER` and
`SEMANTICZ_TEST_VIRTUOSO_PASSWORD`. Use `--rerun` when changing test-server
environment variables so Gradle does not reuse an earlier skipped run.


## Usage

| semanticz-connectors | Java | Jena |
|----------------------|------|------|
| 1.x                  | 11   | 4    |
| 2.x                  | 17   | 5    |

Full list of versions of the given branch is in [gradle/libs.versions.toml](gradle/libs.versions.toml).

Two usage scenarios are anticipated:
1. Dedicated connector usage, e.g. for gradle:
```
implementation("zone.cogni.semanticz:semanticz-connector-fuseki:1.0.0")
implementation("zone.cogni.semanticz:semanticz-connectors-common:1.0.0")
```

2. Spring usage, e.g. for gradle:
```
implementation("zone.cogni.semanticz:semanticz-connectors-spring:1.0.0")
implementation("zone.cogni.semanticz:semanticz-connectors-common:1.0.0")
```

For details refer to the example project [example-spring-with-fuseki](examples/example-spring-with-fuseki).