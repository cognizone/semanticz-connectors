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

import com.sun.net.httpserver.BasicAuthenticator;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/** Reusable HTTP transport contract; does not split updates or interpret RDF. */
public abstract class AbstractUpdateTransportTest {
  private HttpServer server;
  private HttpContext context;
  private final ConcurrentLinkedQueue<Request> requests = new ConcurrentLinkedQueue<>();
  private int responseStatus;
  private String responseBody;
  private int challenges;

  protected abstract String updatePath();
  protected abstract Consumer<String> createExecutor(String baseUrl, String user, String password);

  protected String errorResponseBody(RuntimeException error) { return error.getMessage(); }
  protected String expectedContentType() { return "application/sparql-update; charset=UTF-8"; }

  @BeforeEach
  public void startServer() throws IOException {
    responseStatus = 204;
    responseBody = "";
    challenges = 0;
    requests.clear();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    context = server.createContext(updatePath(), exchange -> {
      requests.add(new Request(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
          exchange.getRequestHeaders().getFirst("Content-Type"), exchange.getRequestBody().readAllBytes()));
      byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(responseStatus, responseStatus == 204 ? -1 : body.length);
      if (responseStatus != 204) exchange.getResponseBody().write(body);
      exchange.close();
    });
    server.start();
  }

  @AfterEach
  public void stopServer() { if (server != null) server.stop(0); }

  private Consumer<String> executor(String user, String password) {
    return createExecutor("http://127.0.0.1:" + server.getAddress().getPort(), user, password);
  }

  @Test
  public void sendsSmallUpdate() {
    assertUpdate(executor(null, null), "INSERT DATA { <urn:test:s> <urn:test:p> <urn:test:o> }");
  }

  @Test
  public void preservesUnicodeAndFormMetacharacters() {
    assertUpdate(executor(null, null),
        "INSERT DATA { <urn:test:s> <urn:test:p> \"žluťoučký 日本語 😀 + & = %\" }");
  }

  @Test
  public void sendsUpdateLargerThanDefaultServletFormLimits() {
    // Use real SPARQL data: parsers may strip comments before sending the request.
    String update = "INSERT DATA { <urn:test:s> <urn:test:p> \"" + "x".repeat(2 * 1024 * 1024) + "\" }";
    assertUpdate(executor(null, null), update);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 2097152})
  public void replaysUpdateAfterBasicAuthenticationChallenge(int padding) {
    context.setAuthenticator(new BasicAuthenticator("transport-test") {
      @Override public Result authenticate(com.sun.net.httpserver.HttpExchange exchange) {
        Result result = super.authenticate(exchange);
        if (result instanceof Retry) challenges++;
        return result;
      }
      @Override public boolean checkCredentials(String user, String password) {
        return "test-user".equals(user) && "test-password".equals(password);
      }
    });
    assertUpdate(executor("test-user", "test-password"),
        "INSERT DATA { <urn:test:s> <urn:test:p> \"é + &" + "x".repeat(padding) + "\" }");
    assertTrue(challenges > 0, "test must exercise an authentication retry");
  }

  @Test
  public void exposesStatusAndResponseBodyOnClientError() { assertError(400); }

  @Test
  public void exposesUnauthorizedResponse() { assertError(401); }

  @Test
  public void exposesForbiddenResponse() { assertError(403); }

  @Test
  public void exposesStatusAndResponseBodyOnServerError() { assertError(503); }

  private void assertError(int status) {
    responseStatus = status;
    responseBody = "Update rejected by transport test";
    // Valid SPARQL reaches the server even for connectors which parse locally.
    var error = assertThrows(RuntimeException.class,
        () -> executor(null, null).accept("INSERT DATA { <urn:test:s> <urn:test:p> <urn:test:o> }"));
    assertTrue(error.getMessage().contains(Integer.toString(status)), error::toString);
    assertTrue(errorResponseBody(error).contains(responseBody), error::toString);
    assertEquals(1, requests.size());
  }

  private void assertUpdate(Consumer<String> executor, String update) {
    executor.accept(update);
    assertEquals(1, requests.size(), "one successful update request, including after authentication");
    var request = requests.remove();
    assertEquals("POST", request.method());
    assertEquals(updatePath(), request.path());
    assertEquals(expectedContentType().toLowerCase(java.util.Locale.ROOT),
        request.contentType().toLowerCase(java.util.Locale.ROOT));
    assertArrayEquals(update.getBytes(StandardCharsets.UTF_8), request.body());
  }

  private record Request(String method, String path, String contentType, byte[] body) {}
}
