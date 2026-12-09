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

package zone.cogni.semanticz.connectors.fuseki;

import org.apache.jena.fuseki.main.FusekiServer;
import org.apache.jena.query.DatasetFactory;
import org.junit.jupiter.api.Test;
import zone.cogni.semanticz.connectors.utils.UpdateEndpointContract;

class FusekiUpdateEndpointTest {
  @Test
  void verifiesUpdatesAgainstFuseki() {
    var dataset = DatasetFactory.createTxnMem();
    var server = FusekiServer.create().loopback(true).port(0).add("/dataset", dataset).build();
    server.start();
    try {
      var config = new FusekiConfig();
      config.setUrl("http://127.0.0.1:" + server.getPort() + "/dataset");
      var service = new FusekiSparqlService(config);
      UpdateEndpointContract.verify(service::executeUpdateQuery, service::executeAskQuery);
    } finally {
      server.stop();
      dataset.close();
    }
  }
}
