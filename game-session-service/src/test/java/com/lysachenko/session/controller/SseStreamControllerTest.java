package com.lysachenko.session.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lysachenko.session.communication.sse.SseEmitterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(SseStreamController.class)
@TestPropertySource(properties = "feature.realtime.mode=sse")
class SseStreamControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private SseEmitterRegistry registry;

  @Test
  void streamDelegatesToRegistryAndReturnsAnEventStream() throws Exception {
    // A real emitter stays open indefinitely, waiting for future publish() calls - MockMvc's
    // asyncDispatch needs the async processing to actually finish, so complete it upfront; we're
    // only asserting the controller wires the session id through correctly, not real streaming.
    SseEmitter emitter = new SseEmitter();
    emitter.complete();
    when(registry.register("session-1")).thenReturn(emitter);

    MvcResult result = mockMvc.perform(get("/api/v1/sessions/session-1/stream"))
        .andExpect(request().asyncStarted())
        .andReturn();

    mockMvc.perform(asyncDispatch(result))
        .andExpect(status().isOk());

    verify(registry).register("session-1");
  }
}
