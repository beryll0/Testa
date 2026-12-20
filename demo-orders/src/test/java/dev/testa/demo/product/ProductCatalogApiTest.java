package dev.testa.demo.product;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.testa.demo.support.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** FR-01 — Product catalog. */
@Tag("FR-01")
class ProductCatalogApiTest extends ApiTestBase {

    @Test
    @Tag("DEMO-CAT-001")
    @DisplayName("DEMO-CAT-001: The product list contains the expected product fields")
    void productListContainsExpectedFields() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$[0].price").value("749.90"))
                .andExpect(jsonPath("$[0].stock").value(10))
                .andExpect(jsonPath("$[*].id").isNotEmpty())
                .andExpect(jsonPath("$[*].name").isNotEmpty())
                .andExpect(jsonPath("$[*].price").isNotEmpty())
                .andExpect(jsonPath("$[*].stock").isNotEmpty())
                .andExpect(jsonPath("$[2].id").value(3))
                .andExpect(jsonPath("$[2].price").value("4999.00"));
    }

    @Test
    @Tag("DEMO-CAT-002")
    @DisplayName("DEMO-CAT-002: A non-existent product id returns 404")
    void unknownProductReturns404() throws Exception {
        mvc.perform(get("/api/v1/products/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404));

        // For comparison: an existing product returns 200.
        mvc.perform(get("/api/v1/products/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }
}
