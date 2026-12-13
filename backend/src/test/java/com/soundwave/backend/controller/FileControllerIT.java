package com.soundwave.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void uploadRequiresAuthentication() throws Exception {
        mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(new MockMultipartFile("file", "cover.png", "image/png",
                                new byte[]{1, 2, 3})))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "fileUploader", roles = "USER")
    void uploadImageReturnsPublicUrl() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(new MockMultipartFile("file", "cover.png", "image/png",
                                new byte[]{1, 2, 3})))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("image"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertTrue(body.get("url").asText().startsWith("/api/v1/files/"));
        assertTrue(body.get("url").asText().endsWith(".png"));
    }

    @Test
    @WithMockUser(username = "fileUploader", roles = "USER")
    void uploadAudioReturnsPublicUrl() throws Exception {
        mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(new MockMultipartFile("file", "song.mp3", "audio/mpeg",
                                new byte[]{1, 2, 3})))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("audio"));
    }

    @Test
    @WithMockUser(username = "fileUploader", roles = "USER")
    void uploadUnsupportedTypeRejected() throws Exception {
        mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(new MockMultipartFile("file", "doc.txt", "text/plain",
                                "hello".getBytes())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "fileUploader", roles = "USER")
    void uploadWrongExtensionRejected() throws Exception {
        mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(new MockMultipartFile("file", "cover.sh", "image/png",
                                new byte[]{1})))
                .andExpect(status().isBadRequest());
    }
}