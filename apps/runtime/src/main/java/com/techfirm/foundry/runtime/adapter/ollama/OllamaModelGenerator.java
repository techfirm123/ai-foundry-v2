package com.techfirm.foundry.runtime.adapter.ollama;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationCompleted;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationOptions;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationToken;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationUsage;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class OllamaModelGenerator implements ModelGenerator {

  private static final ProviderId DEFAULT_PROVIDER_ID = ProviderId.of("ollama");

  private final ProviderId providerId;
  private final RestClient restClient;
  private final ObjectMapper objectMapper;

  public OllamaModelGenerator(RestClient restClient, ObjectMapper objectMapper) {
    this(DEFAULT_PROVIDER_ID, restClient, objectMapper);
  }

  public OllamaModelGenerator(
      ProviderId providerId, RestClient restClient, ObjectMapper objectMapper) {
    this.providerId = Objects.requireNonNull(providerId, "Provider ID is required.");
    this.restClient = Objects.requireNonNull(restClient, "Rest client is required.");
    this.objectMapper = Objects.requireNonNull(objectMapper, "Object mapper is required.");
  }

  @Override
  public GenerationResult generate(GenerationRequest request) {
    validateRequest(request);

    try {
      JsonNode response =
          restClient
              .post()
              .uri("/api/chat")
              .contentType(MediaType.APPLICATION_JSON)
              .body(toRequestBody(request, false))
              .retrieve()
              .body(JsonNode.class);

      if (response == null) {
        throw new ModelGenerationException("Ollama returned an empty generation response.");
      }

      String content = response.path("message").path("content").asText(null);

      if (content == null) {
        throw new ModelGenerationException(
            "Ollama returned a generation response without message content.");
      }

      return new GenerationResult(
          request.modelReference(),
          content,
          finishReason(response.path("done_reason").asText(null)),
          usage(response));
    } catch (RestClientException exception) {
      throw new ModelGenerationException("Ollama generation request failed.", exception);
    }
  }

  @Override
  public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
    validateRequest(request);

    return subscriber -> {
      Objects.requireNonNull(subscriber, "Subscriber is required.");

      StreamSubscription subscription = new StreamSubscription(subscriber, request);
      subscriber.onSubscribe(subscription);
    };
  }

  private void validateRequest(GenerationRequest request) {
    Objects.requireNonNull(request, "Generation request is required.");

    if (!providerId.equals(request.modelReference().providerId())) {
      throw new ModelGenerationException(
          "Generation request targets provider "
              + request.modelReference().providerId().value()
              + " but this Ollama adapter is registered as "
              + providerId.value()
              + ".");
    }
  }

  private Map<String, Object> toRequestBody(GenerationRequest request, boolean stream) {
    List<Map<String, String>> messages =
        request.messages().stream().map(this::toOllamaMessage).toList();

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("model", request.modelReference().modelId());
    body.put("messages", messages);
    body.put("stream", stream);

    Map<String, Object> options = toOllamaOptions(request.options());

    if (!options.isEmpty()) {
      body.put("options", options);
    }

    return body;
  }

  private Map<String, String> toOllamaMessage(ChatMessage message) {
    return Map.of(
        "role", message.role().name().toLowerCase(),
        "content", message.content());
  }

  private Map<String, Object> toOllamaOptions(GenerationOptions options) {
    Map<String, Object> result = new LinkedHashMap<>();

    options.maxOutputTokens().ifPresent(value -> result.put("num_predict", value));
    options.temperature().ifPresent(value -> result.put("temperature", value));
    options.topP().ifPresent(value -> result.put("top_p", value));

    if (!options.stopSequences().isEmpty()) {
      result.put("stop", options.stopSequences());
    }

    return result;
  }

  private Optional<GenerationUsage> usage(JsonNode response) {
    JsonNode promptTokens = response.get("prompt_eval_count");
    JsonNode outputTokens = response.get("eval_count");

    if (promptTokens == null || outputTokens == null) {
      return Optional.empty();
    }

    if (!promptTokens.canConvertToInt() || !outputTokens.canConvertToInt()) {
      return Optional.empty();
    }

    int input = promptTokens.asInt();
    int output = outputTokens.asInt();

    if (input < 0 || output < 0) {
      return Optional.empty();
    }

    return Optional.of(new GenerationUsage(input, output, input + output));
  }

  private GenerationFinishReason finishReason(String reason) {
    if (reason == null || reason.isBlank() || reason.equalsIgnoreCase("stop")) {
      return GenerationFinishReason.STOP;
    }

    if (reason.equalsIgnoreCase("length")) {
      return GenerationFinishReason.LENGTH;
    }

    if (reason.equalsIgnoreCase("content_filter")) {
      return GenerationFinishReason.CONTENT_FILTER;
    }

    return GenerationFinishReason.OTHER;
  }

  private final class StreamSubscription implements Flow.Subscription {

    private final Flow.Subscriber<? super GenerationEvent> subscriber;
    private final GenerationRequest request;
    private final AtomicLong demand = new AtomicLong();
    private final AtomicBoolean cancelled = new AtomicBoolean();
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicReference<InputStream> activeStream = new AtomicReference<>();
    private final Object demandMonitor = new Object();

    private volatile Thread worker;

    private StreamSubscription(
        Flow.Subscriber<? super GenerationEvent> subscriber, GenerationRequest request) {
      this.subscriber = subscriber;
      this.request = request;
    }

    @Override
    public void request(long count) {
      if (count <= 0) {
        cancel();
        subscriber.onError(
            new IllegalArgumentException("Reactive stream demand must be greater than zero."));
        return;
      }

      demand.getAndUpdate(
          current -> {
            long updated = current + count;
            return updated < 0 ? Long.MAX_VALUE : updated;
          });

      synchronized (demandMonitor) {
        demandMonitor.notifyAll();
      }

      if (started.compareAndSet(false, true) && !cancelled.get()) {
        worker = Thread.ofVirtual().start(this::execute);
      }
    }

    @Override
    public void cancel() {
      if (!cancelled.compareAndSet(false, true)) {
        return;
      }

      InputStream inputStream = activeStream.getAndSet(null);

      if (inputStream != null) {
        try {
          inputStream.close();
        } catch (IOException ignored) {
          // Cancellation is best-effort; the worker is also interrupted.
        }
      }

      Thread currentWorker = worker;

      if (currentWorker != null) {
        currentWorker.interrupt();
      }

      synchronized (demandMonitor) {
        demandMonitor.notifyAll();
      }
    }

    private void execute() {
      try {
        restClient
            .post()
            .uri("/api/chat")
            .contentType(MediaType.APPLICATION_JSON)
            .body(toRequestBody(request, true))
            .exchange(
                (clientRequest, clientResponse) -> {
                  if (!clientResponse.getStatusCode().is2xxSuccessful()) {
                    throw new ModelGenerationException(
                        "Ollama streaming request failed with HTTP status "
                            + clientResponse.getStatusCode().value()
                            + ".");
                  }

                  InputStream inputStream = clientResponse.getBody();
                  activeStream.set(inputStream);

                  try (BufferedReader reader =
                      new BufferedReader(
                          new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                    readStream(reader);
                  } finally {
                    activeStream.compareAndSet(inputStream, null);
                  }

                  return null;
                });

        if (!cancelled.get()) {
          subscriber.onComplete();
        }
      } catch (Exception exception) {
        if (!cancelled.get()) {
          subscriber.onError(
              exception instanceof ModelGenerationException
                  ? exception
                  : new ModelGenerationException("Ollama streaming generation failed.", exception));
        }
      }
    }

    private void readStream(BufferedReader reader) throws IOException {
      String line;
      boolean completed = false;

      while (!cancelled.get() && (line = reader.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }

        awaitDemand();

        if (cancelled.get()) {
          return;
        }

        JsonNode event = objectMapper.readTree(line);

        if (event.hasNonNull("error")) {
          throw new ModelGenerationException(event.path("error").asText());
        }

        String content = event.path("message").path("content").asText("");

        if (!content.isEmpty()) {
          subscriber.onNext(new GenerationToken(content));
        }

        if (event.path("done").asBoolean(false)) {
          GenerationCompleted completion =
              new GenerationCompleted(
                  finishReason(event.path("done_reason").asText(null)), usage(event));

          subscriber.onNext(completion);
          completed = true;
          return;
        }
      }

      if (!cancelled.get() && !completed) {
        throw new ModelGenerationException("Ollama streaming response ended before completion.");
      }
    }

    private void awaitDemand() {
      synchronized (demandMonitor) {
        while (demand.get() == 0 && !cancelled.get()) {
          try {
            demandMonitor.wait();
          } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            cancel();
            return;
          }
        }

        if (!cancelled.get()) {
          demand.decrementAndGet();
        }
      }
    }
  }
}
