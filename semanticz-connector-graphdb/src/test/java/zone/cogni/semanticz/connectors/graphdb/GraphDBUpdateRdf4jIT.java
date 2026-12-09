/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package zone.cogni.semanticz.connectors.graphdb;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Uses a disposable repository on a local RDF4J server with default servlet form limits. */
@EnabledIfEnvironmentVariable(named = "SEMANTICZ_TEST_RDF4J_URL", matches = "http://(localhost|127\\.0\\.0\\.1):[0-9]+/rdf4j-server")
class GraphDBUpdateRdf4jIT {
  @Test
  void rawLargeUpdateSucceedsWhereTheSameFormUpdateFails() throws Exception {
    var server = System.getenv("SEMANTICZ_TEST_RDF4J_URL");
    var repository = "transport-regression-" + UUID.randomUUID();
    var repositoryUrl = server + "/repositories/" + repository;
    var http = HttpClient.newHttpClient();
    var configTtl = """
            @prefix config: <tag:rdf4j.org,2023:config/> .
            [] a config:Repository ; config:rep.id "%s" ;
               config:rep.impl [ config:rep.type "openrdf:SailRepository" ;
                 config:sail.impl [ config:sail.type "openrdf:MemoryStore" ] ] .
            """.formatted(repository);
    var created = http.send(HttpRequest.newBuilder(URI.create(repositoryUrl))
            .header("Content-Type", "text/turtle").PUT(HttpRequest.BodyPublishers.ofString(configTtl)).build(),
            HttpResponse.BodyHandlers.ofString());
    assertEquals(2, created.statusCode() / 100, created.body());
    Throwable failure = null;
    try {
      var config = new GraphDBConfig();
      config.setUrl(server);
      config.setRepository(repository);
      var service = new GraphDBSparqlService(config);
      var triple = "<urn:test:transport> <urn:test:value> \"žluťoučký 日本語 + & = %\"";
      service.executeUpdateQuery("INSERT DATA { <urn:test:small> <urn:test:p> <urn:test:o> }");
      assertTrue(service.executeAskQuery("ASK { <urn:test:small> <urn:test:p> <urn:test:o> }"));
      var update = "# " + "x".repeat(2 * 1024 * 1024) + "\nINSERT DATA { " + triple + " }";
      var rejected = http.send(HttpRequest.newBuilder(URI.create(repositoryUrl + "/statements"))
              .header("Content-Type", "application/x-www-form-urlencoded")
              .POST(HttpRequest.BodyPublishers.ofString("update=" + URLEncoder.encode(update, StandardCharsets.UTF_8)))
              .build(), HttpResponse.BodyHandlers.ofString());
      assertTrue(rejected.statusCode() == 415 || rejected.statusCode() == 500,
              "Expected form-limit failure: " + rejected.statusCode() + ": " + rejected.body());
      assertTrue(rejected.body().contains("Unsupported MIME type") || rejected.body().contains("Unable to parse form content"),
              rejected.body());
      service.executeUpdateQuery(update);
      assertTrue(service.executeAskQuery("ASK { " + triple + " }"));
      var error = assertThrows(RuntimeException.class, () -> service.executeUpdateQuery("invalid update"));
      assertTrue(error.getMessage().contains("400"), error.getMessage());
    } catch (Exception | Error error) {
      failure = error;
      throw error;
    } finally {
      try {
        var deleted = http.send(HttpRequest.newBuilder(URI.create(repositoryUrl)).DELETE().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(2, deleted.statusCode() / 100, deleted.body());
      } catch (Exception | Error cleanupError) {
        if (failure == null) throw cleanupError;
        if (failure != cleanupError) failure.addSuppressed(cleanupError);
      }
    }
  }
}
