package com.intake.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "intake.llm.mode=replay",
        "intake.catalog.path=../catalog/field_catalog.json",
        "intake.documents.path=../documents",
        "intake.fixtures.path=../fixtures",
        "intake.out.path=../out"
})
class ApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void catalog_endpoint_returns_catalog() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.catalog_version").value("1.0"))
                .andExpect(jsonPath("$.fields.length()").value(16));
    }

    @Test
    void documents_list_includes_D01() throws Exception {
        mvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='D01')]").exists());
    }

    @Test
    void document_detail_returns_text_and_extraction() throws Exception {
        mvc.perform(get("/api/documents/D01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("D01"))
                .andExpect(jsonPath("$.text").isNotEmpty())
                .andExpect(jsonPath("$.extraction.document_id").value("D01"));
    }

    @Test
    void unknown_document_returns_404() throws Exception {
        mvc.perform(get("/api/documents/DOES_NOT_EXIST"))
                .andExpect(status().isNotFound());
    }
}
