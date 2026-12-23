package com.techfirm.foundry.runtime.adapter.ollama;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderStatus;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OllamaModelProviderTest {

  private static final String BASE_URL = "http://localhost:11434";

  private MockRestServiceServer server;

  private OllamaModelProvider provider;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);

    server = MockRestServiceServer.bindTo(builder).build();

    provider = new OllamaModelProvider(builder.build(), BASE_URL);
  }

  @Test
  void shouldReportProviderAsAvailableWhenVersionEndpointSucceeds() {
    server
        .expect(requestTo(BASE_URL + "/api/version"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                """
          {
            "version": "0.14.0"
          }
          """,
                MediaType.APPLICATION_JSON));

    assertEquals(ProviderId.of("ollama"), provider.providerId());
    assertEquals(ProviderStatus.AVAILABLE, provider.checkHealth().status());

    server.verify();
  }

  @Test
  void shouldReportProviderAsUnavailableWhenVersionEndpointFails() {
    server
        .expect(requestTo(BASE_URL + "/api/version"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertEquals(ProviderStatus.UNAVAILABLE, provider.checkHealth().status());

    server.verify();
  }

  @Test
  void shouldDiscoverInstalledModels() {
    server
        .expect(requestTo(BASE_URL + "/api/tags"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                """
          {
            "models": [
              {
                "name": "qwen3:14b",
                "model": "qwen3:14b",
                "size": 9000000000
              },
              {
                "name": "llama3.2:3b",
                "model": "llama3.2:3b",
                "size": 2000000000
              }
            ]
          }
          """,
                MediaType.APPLICATION_JSON));

    var models = provider.listModels();

    assertEquals(2, models.size());

    assertEquals(
        List.of("llama3.2:3b", "qwen3:14b"),
        models.stream().map(model -> model.reference().modelId()).sorted().toList());

    assertEquals(
        List.of("ollama", "ollama"),
        models.stream().map(model -> model.reference().providerId().value()).toList());

    server.verify();
  }

  @Test
  void shouldReturnEmptyListWhenNoModelsAreInstalled() {
    server
        .expect(requestTo(BASE_URL + "/api/tags"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                """
          {
            "models": []
          }
          """,
                MediaType.APPLICATION_JSON));

    assertEquals(List.of(), provider.listModels());

    server.verify();
  }

  @Test
  void shouldUseModelFieldWhenNameIsMissing() {
    server
        .expect(requestTo(BASE_URL + "/api/tags"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                """
          {
            "models": [
              {
                "model": "qwen3:14b"
              }
            ]
          }
          """,
                MediaType.APPLICATION_JSON));

    assertEquals("qwen3:14b", provider.listModels().getFirst().reference().modelId());

    server.verify();
  }

  @Test
  void shouldThrowProviderUnavailableExceptionWhenModelDiscoveryFails() {
    server
        .expect(requestTo(BASE_URL + "/api/tags"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThrows(OllamaProviderUnavailableException.class, provider::listModels);

    server.verify();
  }
}
