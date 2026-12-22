package com.productapp.catalog;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Functional test: real security, database, migrations and cache.
@SpringBootTest
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void productsRequireToken() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void fullProductLifecycle() throws Exception {
        String credentials = "{\"username\":\"tester\",\"password\":\"secret123\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isConflict());
        String login = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + JsonPath.<String>read(login, "$.token");

        String created = async(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Desk Lamp\",\"price\":25.50}"), bearer)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        async(get("/api/products?name=lamp&minPrice=20&maxPrice=30"), bearer)
                .andExpect(jsonPath("$.totalItems").value(1));
        async(get("/api/products").param("name", "%"), bearer)
                .andExpect(jsonPath("$.totalItems").value(0));
        async(get("/api/products/" + id), bearer)
                .andExpect(jsonPath("$.name").value("Desk Lamp"));

        async(put("/api/products/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Floor Lamp\",\"price\":40}"), bearer)
                .andExpect(status().isOk());
        // proves the cached entry was evicted
        async(get("/api/products/" + id), bearer)
                .andExpect(jsonPath("$.name").value("Floor Lamp"));

        async(delete("/api/products/" + id), bearer).andExpect(status().isNoContent());
        async(get("/api/products/" + id), bearer).andExpect(status().isNotFound());
    }

    private ResultActions async(MockHttpServletRequestBuilder builder, String bearer) throws Exception {
        MvcResult started = mvc.perform(builder.header("Authorization", bearer)).andReturn();
        started.getAsyncResult();
        return mvc.perform(asyncDispatch(started));
    }
}
