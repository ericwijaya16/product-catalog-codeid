package com.productapp.catalog.product;

import com.productapp.catalog.common.GlobalExceptionHandler;
import com.productapp.catalog.common.NotFoundException;
import com.productapp.catalog.product.controller.ProductController;
import com.productapp.catalog.product.dto.PageResponse;
import com.productapp.catalog.product.dto.ProductResponse;
import com.productapp.catalog.product.service.ProductFilter;
import com.productapp.catalog.product.service.ProductService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    private static final String VALID = """
            {"name":"Keyboard","description":"Mechanical","price":49.90}""";

    @Mock
    ProductService service;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        // run "async" work on the calling thread so the tests stay deterministic
        mvc = MockMvcBuilders.standaloneSetup(new ProductController(service, Runnable::run))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        ProductFilter filter = new ProductFilter("key", BigDecimal.ONE, BigDecimal.TEN);
        when(service.search(filter, 0, 20))
                .thenReturn(new PageResponse<>(List.of(keyboard()), 0, 20, 1, 1));

        perform(get("/api/products?name=key&minPrice=1&maxPrice=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Keyboard"));
    }

    @Test
    void rejectsInvertedPriceRange() throws Exception {
        mvc.perform(get("/api/products?minPrice=10&maxPrice=1"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsOversizedPage() throws Exception {
        mvc.perform(get("/api/products?size=1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getReturnsProduct() throws Exception {
        when(service.get(1)).thenReturn(keyboard());

        perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(49.90));
    }

    @Test
    void getUnknownProductReturns404() throws Exception {
        when(service.get(9)).thenThrow(new NotFoundException("Product 9 not found"));

        perform(get("/api/products/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product 9 not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(any())).thenReturn(keyboard());

        perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/products/1"));
    }

    @Test
    void createRejectsInvalidBody() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
        verifyNoInteractions(service);
    }

    @Test
    void updateReturnsProduct() throws Exception {
        when(service.update(eq(1), any())).thenReturn(keyboard());

        perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk());
    }

    @Test
    void deleteReturns204() throws Exception {
        perform(delete("/api/products/1")).andExpect(status().isNoContent());
        verify(service).delete(1);
    }

    @Test
    void unexpectedErrorsDoNotLeakDetails() throws Exception {
        doThrow(new IllegalStateException("db password is hunter2")).when(service).delete(1);

        perform(delete("/api/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Something went wrong"));
    }

    private ResultActions perform(MockHttpServletRequestBuilder builder) throws Exception {
        MvcResult started = mvc.perform(builder).andExpect(request().asyncStarted()).andReturn();
        return mvc.perform(asyncDispatch(started));
    }

    private static ProductResponse keyboard() {
        return new ProductResponse(1, "Keyboard", "Mechanical", new BigDecimal("49.90"), new Date());
    }
}
