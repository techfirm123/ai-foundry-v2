package com.techfirm.foundry.runtime.api.modellab;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderUnavailableException;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ModelLabControllerTest {

  private static final ProviderId OLLAMA = ProviderId.of("ollama");

  private ModelCatalog modelCatalog;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    modelCatalog = org.mockito.Mockito.mock(ModelCatalog.class);

    mockMvc =
        MockMvcBuilders.standaloneSetup(new ModelLabController(modelCatalog))
            .setControllerAdvice(new ModelLabExceptionHandler())
            .build();
  }

  @Test
  void shouldListConfiguredProviders() throws Exception {
    when(modelCatalog.listProviders()).thenReturn(List.of(OLLAMA));

    mockMvc
        .perform(get("/api/v1/model-lab/providers"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].providerId").value("ollama"));
  }

  @Test
  void shouldReturnProviderHealth() throws Exception {
    when(modelCatalog.checkProvider(OLLAMA)).thenReturn(ProviderHealth.available(OLLAMA));

    mockMvc
        .perform(get("/api/v1/model-lab/providers/ollama/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.providerId").value("ollama"))
        .andExpect(jsonPath("$.status").value("AVAILABLE"));
  }

  @Test
  void shouldReturnInstalledModels() throws Exception {
    ModelDescriptor model =
        new ModelDescriptor(
            ModelReference.of(OLLAMA, "qwen3:14b"), "qwen3:14b", Optional.of("Qwen 3 model"));

    when(modelCatalog.listModels(OLLAMA)).thenReturn(List.of(model));

    mockMvc
        .perform(get("/api/v1/model-lab/providers/ollama/models"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].providerId").value("ollama"))
        .andExpect(jsonPath("$[0].modelId").value("qwen3:14b"))
        .andExpect(jsonPath("$[0].displayName").value("qwen3:14b"))
        .andExpect(jsonPath("$[0].description").value("Qwen 3 model"));
  }

  @Test
  void shouldReturnNotFoundForUnknownProvider() throws Exception {
    when(modelCatalog.checkProvider(ProviderId.of("unknown")))
        .thenThrow(new ModelProviderNotFoundException(ProviderId.of("unknown")));

    mockMvc
        .perform(get("/api/v1/model-lab/providers/unknown/health"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MODEL_PROVIDER_NOT_FOUND"));
  }

  @Test
  void shouldReturnBadRequestForInvalidProviderId() throws Exception {
    mockMvc
        .perform(get("/api/v1/model-lab/providers/x/health"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_MODEL_LAB_REQUEST"));
  }

  @Test
  void shouldReturnServiceUnavailableWhenModelDiscoveryFails() throws Exception {
    when(modelCatalog.listModels(OLLAMA))
        .thenThrow(
            new ModelProviderUnavailableException(
                "Model provider is unavailable.", new IllegalStateException("Connection failed")));

    mockMvc
        .perform(get("/api/v1/model-lab/providers/ollama/models"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("MODEL_PROVIDER_UNAVAILABLE"));
  }
}
