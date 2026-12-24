package com.techfirm.foundry.runtime.api.provider;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.exception.DuplicateProviderConfigurationException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationConflictException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationNotFoundException;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ProviderControllerTest {

  private static final Instant CREATED_AT = Instant.parse("2026-12-23T10:00:00Z");
  private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");
  private static final ProviderId PROVIDER_ID = ProviderId.of("ollama-local");

  private ProviderManagement providerManagement;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    providerManagement = org.mockito.Mockito.mock(ProviderManagement.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    mockMvc =
        MockMvcBuilders.standaloneSetup(new ProviderController(providerManagement, clock))
            .setControllerAdvice(new ProviderExceptionHandler())
            .build();
  }

  @Test
  void shouldRegisterProviderUsingInjectedClock() throws Exception {
    ProviderConfiguration configuration = configuration(true);

    when(providerManagement.register(org.mockito.ArgumentMatchers.any())).thenReturn(configuration);

    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "Local Ollama",
              "endpoint": "http://localhost:11434",
              "credentialReference": null,
              "enabled": true
            }
            """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/v1/providers/ollama-local"))
        .andExpect(jsonPath("$.providerId").value("ollama-local"))
        .andExpect(jsonPath("$.providerType").value("ollama"))
        .andExpect(jsonPath("$.enabled").value(true))
        .andExpect(jsonPath("$.revision").value(0));

    verify(providerManagement)
        .register(
            org.mockito.ArgumentMatchers.argThat(
                candidate ->
                    candidate.createdAt().equals(NOW) && candidate.updatedAt().equals(NOW)));
  }

  @Test
  void shouldListProviders() throws Exception {
    when(providerManagement.list()).thenReturn(List.of(configuration(true)));

    mockMvc
        .perform(get("/api/v1/providers"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].providerId").value("ollama-local"))
        .andExpect(jsonPath("$[0].displayName").value("Local Ollama"));
  }

  @Test
  void shouldGetProvider() throws Exception {
    when(providerManagement.get(PROVIDER_ID)).thenReturn(configuration(true));

    mockMvc
        .perform(get("/api/v1/providers/ollama-local"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.providerId").value("ollama-local"))
        .andExpect(jsonPath("$.endpoint").value("http://localhost:11434"));
  }

  @Test
  void shouldUpdateProviderUsingInjectedClock() throws Exception {
    ProviderConfiguration current = configuration(true);
    ProviderConfiguration updated =
        current.revise(
            "Development Ollama",
            Optional.of(URI.create("http://localhost:11435")),
            Optional.empty(),
            true,
            NOW);

    when(providerManagement.get(PROVIDER_ID)).thenReturn(current);
    when(providerManagement.update(
            org.mockito.ArgumentMatchers.eq(PROVIDER_ID),
            org.mockito.ArgumentMatchers.eq(0L),
            org.mockito.ArgumentMatchers.any()))
        .thenReturn(updated);

    mockMvc
        .perform(
            put("/api/v1/providers/ollama-local")
                .contentType("application/json")
                .content(
                    """
            {
              "expectedRevision": 0,
              "displayName": "Development Ollama",
              "endpoint": "http://localhost:11435",
              "credentialReference": null,
              "enabled": true
            }
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.displayName").value("Development Ollama"))
        .andExpect(jsonPath("$.revision").value(1));

    verify(providerManagement)
        .update(
            org.mockito.ArgumentMatchers.eq(PROVIDER_ID),
            org.mockito.ArgumentMatchers.eq(0L),
            org.mockito.ArgumentMatchers.argThat(candidate -> candidate.updatedAt().equals(NOW)));
  }

  @Test
  void shouldSetProviderEnabledState() throws Exception {
    ProviderConfiguration disabled = configuration(true).withEnabled(false, NOW);

    when(providerManagement.setEnabled(PROVIDER_ID, 0, false)).thenReturn(disabled);

    mockMvc
        .perform(
            patch("/api/v1/providers/ollama-local/enabled")
                .contentType("application/json")
                .content(
                    """
            {
              "expectedRevision": 0,
              "enabled": false
            }
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.enabled").value(false))
        .andExpect(jsonPath("$.revision").value(1));

    verify(providerManagement).setEnabled(PROVIDER_ID, 0, false);
  }

  @Test
  void shouldReturnNotFoundForUnknownProvider() throws Exception {
    when(providerManagement.get(PROVIDER_ID))
        .thenThrow(new ProviderConfigurationNotFoundException(PROVIDER_ID));

    mockMvc
        .perform(get("/api/v1/providers/ollama-local"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROVIDER_NOT_FOUND"));
  }

  @Test
  void shouldReturnConflictForDuplicateProvider() throws Exception {
    when(providerManagement.register(org.mockito.ArgumentMatchers.any()))
        .thenThrow(new DuplicateProviderConfigurationException(PROVIDER_ID));

    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "Local Ollama",
              "endpoint": "http://localhost:11434",
              "credentialReference": null,
              "enabled": true
            }
            """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PROVIDER_ALREADY_EXISTS"));
  }

  @Test
  void shouldReturnConflictForStaleUpdate() throws Exception {
    when(providerManagement.get(PROVIDER_ID)).thenReturn(configuration(true));
    when(providerManagement.update(
            org.mockito.ArgumentMatchers.eq(PROVIDER_ID),
            org.mockito.ArgumentMatchers.eq(0L),
            org.mockito.ArgumentMatchers.any()))
        .thenThrow(new ProviderConfigurationConflictException(PROVIDER_ID));

    mockMvc
        .perform(
            put("/api/v1/providers/ollama-local")
                .contentType("application/json")
                .content(
                    """
            {
              "expectedRevision": 0,
              "displayName": "Updated",
              "endpoint": "http://localhost:11434",
              "credentialReference": null,
              "enabled": true
            }
            """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PROVIDER_CONFLICT"));
  }

  @Test
  void shouldRejectInvalidProviderId() throws Exception {
    mockMvc
        .perform(get("/api/v1/providers/INVALID"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));
  }

  @Test
  void shouldRejectNullRegistrationRequest() throws Exception {
    mockMvc
        .perform(post("/api/v1/providers").contentType("application/json").content("null"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectMissingRegistrationFields() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "Local Ollama",
              "endpoint": "http://localhost:11434"
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectBlankDisplayName() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "  ",
              "endpoint": "http://localhost:11434",
              "enabled": true
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectNegativeExpectedRevision() throws Exception {
    mockMvc
        .perform(
            put("/api/v1/providers/ollama-local")
                .contentType("application/json")
                .content(
                    """
            {
              "expectedRevision": -1,
              "displayName": "Updated",
              "endpoint": "http://localhost:11434",
              "enabled": true
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectMissingEnabledStateForUpdate() throws Exception {
    mockMvc
        .perform(
            put("/api/v1/providers/ollama-local")
                .contentType("application/json")
                .content(
                    """
            {
              "expectedRevision": 0,
              "displayName": "Updated",
              "endpoint": "http://localhost:11434"
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectMalformedEndpoint() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "Local Ollama",
              "endpoint": "http://[invalid",
              "enabled": true
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  @Test
  void shouldRejectMalformedCredentialReference() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/providers")
                .contentType("application/json")
                .content(
                    """
            {
              "providerId": "ollama-local",
              "providerType": "ollama",
              "displayName": "Local Ollama",
              "endpoint": "http://localhost:11434",
              "credentialReference": "not-a-uuid",
              "enabled": true
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROVIDER_REQUEST"));

    verifyNoInteractions(providerManagement);
  }

  private static ProviderConfiguration configuration(boolean enabled) {
    return ProviderConfiguration.create(
        PROVIDER_ID,
        ProviderType.of("ollama"),
        "Local Ollama",
        Optional.of(URI.create("http://localhost:11434")),
        Optional.empty(),
        enabled,
        CREATED_AT);
  }
}
