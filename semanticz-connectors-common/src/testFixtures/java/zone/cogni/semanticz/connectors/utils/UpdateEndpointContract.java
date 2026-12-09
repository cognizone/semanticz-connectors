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

package zone.cogni.semanticz.connectors.utils;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import static org.junit.jupiter.api.Assertions.*;

/** Semantic checks against real stores, using an isolated graph and one request per update. */
public final class UpdateEndpointContract {
  private UpdateEndpointContract() {}

  public static void verify(Consumer<String> update, Predicate<String> ask) {
    String graph = "urn:semanticz:transport:" + UUID.randomUUID();
    String unicodeTriple = "<urn:test:unicode> <urn:test:p> \"žluťoučký 日本語 😀 + & = %\"";
    String largeTriple = "<urn:test:large> <urn:test:p> \"" + "x".repeat(2 * 1024 * 1024) + "\"";
    Throwable failure = null;
    try {
      update.accept("INSERT DATA { GRAPH <" + graph + "> { <urn:test:small> <urn:test:p> <urn:test:o> } }");
      assertTrue(ask.test("ASK { GRAPH <" + graph + "> { <urn:test:small> <urn:test:p> <urn:test:o> } }"));
      update.accept("INSERT DATA { GRAPH <" + graph + "> { " + unicodeTriple + " } }");
      assertTrue(ask.test("ASK { GRAPH <" + graph + "> { " + unicodeTriple + " } }"));
      update.accept("INSERT DATA { GRAPH <" + graph + "> { " + largeTriple + " } }");
      assertTrue(ask.test("ASK { GRAPH <" + graph + "> { <urn:test:large> <urn:test:p> ?v . FILTER(STRLEN(?v) = 2097152) } }"));
      // Syntax errors must fail, whether detected by the client parser or server.
      assertThrows(RuntimeException.class, () -> update.accept("invalid update"));
    } catch (RuntimeException | Error error) {
      failure = error;
      throw error;
    } finally {
      try {
        update.accept("DROP SILENT GRAPH <" + graph + ">");
      } catch (RuntimeException | Error cleanupError) {
        if (failure == null) throw cleanupError;
        if (failure != cleanupError) failure.addSuppressed(cleanupError);
      }
    }
  }
}
