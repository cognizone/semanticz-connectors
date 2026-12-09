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

package zone.cogni.semanticz.connectors.virtuoso;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import zone.cogni.semanticz.connectors.general.Config;
import zone.cogni.semanticz.connectors.utils.UpdateEndpointContract;
import java.util.function.Consumer;

/** Opt-in test: creates and drops only uniquely named temporary graphs. */
@EnabledIfEnvironmentVariable(named = "SEMANTICZ_TEST_VIRTUOSO_URL", matches = "http://(localhost|127\\.0\\.0\\.1):[0-9]+/sparql-auth")
class VirtuosoUpdateEndpointIT {
  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"sparql", "rdfconnection", "apache"})
  void verifiesAuthenticatedUpdatesAgainstVirtuoso(String implementation) {
    var config = new Config();
    config.setUrl(System.getenv("SEMANTICZ_TEST_VIRTUOSO_URL"));
    config.setUser(System.getenv().getOrDefault("SEMANTICZ_TEST_VIRTUOSO_USER", "dba"));
    config.setPassword(System.getenv().getOrDefault("SEMANTICZ_TEST_VIRTUOSO_PASSWORD", "dba"));
    var service = new VirtuosoSparqlService(config);
    Consumer<String> update = switch (implementation) {
      case "rdfconnection" -> new VirtuosoRdfConnectionRdfStoreService(config.getUrl(), config.getUser(), config.getPassword(), false)::executeUpdateQuery;
      case "apache" -> new VirtuosoApacheHttpClientRdfStoreService(config.getUrl(), config.getUser(), config.getPassword())::executeUpdateQuery;
      default -> service::executeUpdateQuery;
    };
    UpdateEndpointContract.verify(update, service::executeAskQuery);
  }
}
