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

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.Authenticator;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.net.PasswordAuthentication;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.MessageFormat;
import java.time.Duration;

/**
 * Utility methods for JDK11 HttpClient.
 */
public class HttpClientUtils {

  private static final Logger log = LoggerFactory.getLogger(HttpClientUtils.class);

  /**
   * Creates a new HttpClientBuilder. If both username and password is supplied, basic authentication header is generated.
   *
   * @param username username
   * @param password password
   * @return HttpClient.Builder
   */
  public static HttpClient.Builder createHttpClientBuilder(final String username,
      final String password) {
    final HttpClient.Builder httpClientBuilder = HttpClient.newBuilder();

    if (StringUtils.isNoneBlank(username, password)) {
      httpClientBuilder.authenticator(new Authenticator() {
        @Override
        protected PasswordAuthentication getPasswordAuthentication() {
          return new PasswordAuthentication(username, password.toCharArray());
        }
      });
    } else {
      log.error("Endpoint credentials not properly configured");
    }
    return httpClientBuilder;
  }

  /**
   * Creates a new HttpClientBuilder with additional configuration options.
   * If both username and password are supplied, basic authentication is configured.
   *
   * @param username username (optional)
   * @param password password (optional)
   * @param connectTimeout connection timeout (optional, defaults to 5 seconds if null)
   * @param followRedirects whether to follow redirects
   * @param useSystemProxy whether to use system proxy settings
   * @return HttpClient.Builder
   */
  public static HttpClient.Builder createHttpClientBuilder(final String username,
      final String password,
      final Duration connectTimeout,
      final boolean followRedirects,
      final boolean useSystemProxy) {
    final HttpClient.Builder builder = HttpClient.newBuilder()
        .connectTimeout(connectTimeout != null ? connectTimeout : Duration.ofSeconds(5))
        .followRedirects(followRedirects ? HttpClient.Redirect.NORMAL : HttpClient.Redirect.NEVER);

    if (useSystemProxy) {
      builder.proxy(ProxySelector.getDefault());
    }

    if (StringUtils.isNoneBlank(username, password)) {
      builder.authenticator(new Authenticator() {
        @Override
        protected PasswordAuthentication getPasswordAuthentication() {
          return new PasswordAuthentication(username, password.toCharArray());
        }
      });
    } else if (!StringUtils.isAllBlank(username, password)) {
      log.error("Endpoint credentials are incomplete: user='{}', password provided='{}'",
          username, StringUtils.isNotBlank(password));
    }

    return builder;
  }

  /**
   * Simple validation of the 2xx success.
   *
   * @param httpResponse to analyze
   */
  private static void checkOK(HttpResponse<?> httpResponse) {
    if (httpResponse.statusCode() / 100 == 2) {
      return;
    }
    throw new RuntimeException(
        MessageFormat.format("Expected 2xx code, but was {0} with body: {1}",
            httpResponse.statusCode(),
            httpResponse.body()));
  }

  /**
   * Sends one SPARQL Update request as raw UTF-8, bypassing servlet form limits.
   * The update is sent intact; splitting RDF or updates belongs to the caller.
   *
   * @param endpoint SPARQL update endpoint
   * @param update SPARQL update text
   * @param client configured HTTP client, including authentication
   */
  public static void executeSparqlUpdate(String endpoint, String update, HttpClient client) {
    HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
        .POST(HttpRequest.BodyPublishers.ofString(update, StandardCharsets.UTF_8))
        .header(Constants.CONTENT_TYPE, Constants.APPLICATION_SPARQL_UPDATE + "; charset=UTF-8")
        .build();
    execute(request, client);
  }

  /**
   * Executes a request and checks its response for success.
   *
   * @param request HttpRequest to analyze.
   * @param client HttpClient to use.
   */
  public static void execute(final HttpRequest request, final HttpClient client) {
      HttpResponse<String> response = client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).join();
      checkOK(response);
  }
}