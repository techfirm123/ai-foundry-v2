package com.techfirm.foundry.runtime.api.home;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class HomeControllerTest {

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(new HomeController()).build();
  }

  @Test
  void shouldRedirectRootToAgentVerse() throws Exception {
    mockMvc
        .perform(get("/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/agentverse/"));
  }

  @Test
  void shouldForwardAgentVerseEntryPointToIndex() throws Exception {
    mockMvc
        .perform(get("/agentverse/"))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/agentverse/index.html"));
  }

  @Test
  void shouldForwardAgentVerseWithoutTrailingSlashToIndex() throws Exception {
    mockMvc
        .perform(get("/agentverse"))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/agentverse/index.html"));
  }

  @Test
  void shouldForwardStudioEntryPointToIndex() throws Exception {
    mockMvc
        .perform(get("/studio/"))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/studio/index.html"));
  }

  @Test
  void shouldForwardStudioWithoutTrailingSlashToIndex() throws Exception {
    mockMvc
        .perform(get("/studio"))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/studio/index.html"));
  }
}
