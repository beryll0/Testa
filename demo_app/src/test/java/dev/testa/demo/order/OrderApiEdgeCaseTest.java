package dev.testa.demo.order;

import static dev.testa.demo.product.ProductCatalogSeeder.KEYBOARD_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.testa.demo.support.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Additional API behaviour that has no key in the Testa catalog (yet). Runs in the full suite;
 * it carries no DEMO-... tag, so Testa cannot select it by key.
 */
class OrderApiEdgeCaseTest extends ApiTestBase {

    @Test
    @DisplayName("Unknown order returns 404")
    void unknownOrderReturns404() throws Exception {
        getOrder(424242).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    @DisplayName("Order with an unknown product returns 404 and stock is unchanged")
    void unknownProductInOrderIsRejected() throws Exception {
        postOrder("""
                {"items":[{"productId":%d,"quantity":1},{"productId":999,"quantity":1}]}""".formatted(KEYBOARD_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(10);
    }

    @Test
    @DisplayName("Empty item list and malformed JSON return 400")
    void emptyOrMalformedBodyIsRejected() throws Exception {
        postOrder("{\"items\":[]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        postOrder("{broken").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    @DisplayName("Same product sent twice returns 400")
    void duplicateProductIsRejected() throws Exception {
        postOrder("""
                {"items":[{"productId":1,"quantity":1},{"productId":1,"quantity":2}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PRODUCT"));
    }

    @Test
    @DisplayName("Shipped order cannot be cancelled, order cannot be paid twice")
    void terminalAndRepeatedTransitionsAreRejected() throws Exception {
        long id = createOrder(KEYBOARD_ID, 1);
        action(id, "pay").andExpect(status().isOk());
        action(id, "pay").andExpect(status().isConflict());
        action(id, "ship").andExpect(status().isOk());
        action(id, "cancel").andExpect(status().isConflict());
        getOrder(id).andExpect(jsonPath("$.status").value("SHIPPED"));
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(9);
    }

    @Test
    @DisplayName("Cancelling a paid order restores stock")
    void paidOrderCancelRestoresStock() throws Exception {
        long id = createOrder(KEYBOARD_ID, 3);
        action(id, "pay").andExpect(status().isOk());
        action(id, "cancel").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(10);
        action(id, "cancel").andExpect(status().isConflict());
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(10);
    }
}
