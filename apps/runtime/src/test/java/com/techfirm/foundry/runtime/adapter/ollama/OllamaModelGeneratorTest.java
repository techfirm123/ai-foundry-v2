package com.techfirm.foundry.runtime.adapter.ollama;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationCompleted;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationOptions;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationToken;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

class OllamaModelGeneratorTest {

  private static final String BASE_URL = "http://localhost:11434";

  private MockRestServiceServer server;
  private OllamaModelGenerator generator;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
    server = MockRestServiceServer.bindTo(builder).build();
    generator = new OllamaModelGenerator(builder.build(), new ObjectMapper());
  }

  @Test
  void shouldGenerateCompletedResponse() {
    server
        .expect(requestTo(BASE_URL + "/api/chat"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"stream\":false")))
        .andRespond(
            withSuccess(
                """
          {
            "model": "qwen3:9b",
            "message": {
              "role": "assistant",
              "content": "Hello from Ollama"
            },
            "done": true,
            "done_reason": "stop",
            "prompt_eval_count": 10,
            "eval_count": 5
          }
          """,
                MediaType.APPLICATION_JSON));

    var result = generator.generate(request());

    assertEquals("Hello from Ollama", result.content());
    assertEquals(GenerationFinishReason.STOP, result.finishReason());
    assertEquals(15, result.usage().orElseThrow().totalTokens());

    server.verify();
  }

  @Test
  void shouldMapGenerationOptionsToOllamaRequest() {
    server
        .expect(requestTo(BASE_URL + "/api/chat"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"num_predict\":256")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"temperature\":0.7")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"top_p\":0.9")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"stop\":[\"END\"]")))
        .andRespond(
            withSuccess(
                """
          {
            "message": {"content": "Done"},
            "done": true
          }
          """,
                MediaType.APPLICATION_JSON));

    var options =
        new GenerationOptions(Optional.of(256), Optional.of(0.7), Optional.of(0.9), List.of("END"));

    var result =
        generator.generate(
            new GenerationRequest(request().modelReference(), request().messages(), options));

    assertEquals("Done", result.content());
    server.verify();
  }

  @Test
  void shouldFailWhenOllamaReturnsAnErrorStatus() {
    server
        .expect(requestTo(BASE_URL + "/api/chat"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThrows(ModelGenerationException.class, () -> generator.generate(request()));

    server.verify();
  }

  @Test
  void shouldStreamTokensAndCompletionEvent() throws Exception {
    server
        .expect(requestTo(BASE_URL + "/api/chat"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"stream\":true")))
        .andRespond(
            withSuccess(
                """
          {"message":{"content":"Hello"},"done":false}
          {"message":{"content":" there"},"done":false}
          {"message":{"content":""},"done":true,"done_reason":"stop","prompt_eval_count":4,"eval_count":2}
          """,
                MediaType.parseMediaType("application/x-ndjson")));

    List<Object> events = new ArrayList<>();
    CountDownLatch completed = new CountDownLatch(1);

    generator.stream(request())
        .subscribe(
            new Flow.Subscriber<>() {
              @Override
              public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
              }

              @Override
              public void onNext(
                  com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent
                      event) {
                events.add(event);
              }

              @Override
              public void onError(Throwable throwable) {
                events.add(throwable);
                completed.countDown();
              }

              @Override
              public void onComplete() {
                completed.countDown();
              }
            });

    assertTrue(completed.await(5, TimeUnit.SECONDS));
    assertEquals(3, events.size());
    assertEquals("Hello", assertInstanceOf(GenerationToken.class, events.get(0)).text());
    assertEquals(" there", assertInstanceOf(GenerationToken.class, events.get(1)).text());

    GenerationCompleted finish = assertInstanceOf(GenerationCompleted.class, events.get(2));

    assertEquals(GenerationFinishReason.STOP, finish.finishReason());
    assertEquals(6, finish.usage().orElseThrow().totalTokens());

    server.verify();
  }

  @Test
  void shouldPropagateStreamingProviderErrors() throws Exception {
    server
        .expect(requestTo(BASE_URL + "/api/chat"))
        .andRespond(
            withSuccess(
                """
          {"error":"model not found"}
          """,
                MediaType.parseMediaType("application/x-ndjson")));

    CountDownLatch completed = new CountDownLatch(1);
    List<Throwable> errors = new ArrayList<>();

    generator.stream(request())
        .subscribe(
            new Flow.Subscriber<>() {
              @Override
              public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(1);
              }

              @Override
              public void onNext(
                  com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent
                      event) {}

              @Override
              public void onError(Throwable throwable) {
                errors.add(throwable);
                completed.countDown();
              }

              @Override
              public void onComplete() {
                completed.countDown();
              }
            });

    assertTrue(completed.await(5, TimeUnit.SECONDS));
    assertEquals(1, errors.size());
    assertInstanceOf(ModelGenerationException.class, errors.getFirst());

    server.verify();
  }

  private GenerationRequest request() {
    return new GenerationRequest(
        ModelReference.of(ProviderId.of("ollama"), "qwen3:9b"),
        List.of(new ChatMessage(ChatMessage.Role.USER, "Hello")),
        GenerationOptions.defaults());
  }
}
