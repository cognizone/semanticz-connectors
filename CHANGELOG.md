Unreleased
- Calculate one shared release version for all modules.
- Send HTTP SPARQL updates as raw UTF-8 to avoid servlet form-parsing limits.
- Propagate HTTP failures from the deprecated Apache Virtuoso update implementation.
- Upgrade Jena to 5.6.0, JUnit to 5.14.5, Spring to 5.3.39, Vavr to 0.10.7,
  and the Lombok Gradle plugin to 8.10.2 while preserving Java 17 and existing framework major versions.
- added GraphDB RDFConnection implementation

2.0.0
- migration to Java 17 and Jena 5
- added license headers
- build scripts updated for publication to Nexus and Maven Central
- fixing issues with `VirtuosoSparqlService` tests
- added `VirtuosoApacheHttpClientRdfStoreServiceTest` tests
- removing deprecated `CognizoneException` class and `SparqlService.queryForModel` and `SparqlService.upload` methods
- adding `SparqlService.isEmptyGraph` method
- parameterization of integration tests for Virtuoso and GraphDB

1.1.0
- added license headers
- build scripts updated for publication to Nexus and Maven Central
- fixing issues with `VirtuosoSparqlService` tests
- added `VirtuosoApacheHttpClientRdfStoreServiceTest` tests
- removing deprecated `CognizoneException` class and `SparqlService.queryForModel` and `SparqlService.upload` methods
- adding `SparqlService.isEmptyGraph` method
- parameterization of integration tests for Virtuoso and GraphDB

1.0.0
- extracted from ASquare 