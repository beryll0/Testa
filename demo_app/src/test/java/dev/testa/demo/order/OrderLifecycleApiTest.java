package dev.testa.demo.order;

import static dev.testa.demo.product.ProductCatalogSeeder.KEYBOARD_ID;
import static dev.testa.demo.product.ProductCatalogSeeder.MONITOR_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.testa.demo.support.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** FR-03 — Order status transitions and cancellation. */
@Tag("FR-03")
class OrderLifecycleApiTest extends ApiTestBase {

    @Test
    @Tag("DEMO-LIFE-001")
    @DisplayName("DEMO-LIFE-001: A pending order is paid successfully and its status becomes PAID")
    void pendingOrderCanBePaid() throws Exception {
        long id = createOrder(KEYBOARD_ID, 1);

        action(id, "pay")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        getOrder(id).andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    @Tag("DEMO-LIFE-002")
    @DisplayName("DEMO-LIFE-002: A paid order can be shipped and its status becomes SHIPPED")
    void paidOrderCanBeShipped() throws Exception {
        long id = createOrder(KEYBOARD_ID, 1);
        action(id, "pay").andExpect(status().isOk());

        action(id, "ship")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));
        getOrder(id).andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @Test
    @Tag("DEMO-LIFE-003")
    @DisplayName("DEMO-LIFE-003: Shipping an unpaid order is rejected and its status does not change")
    void unpaidOrderCannotBeShipped() throws Exception {
        long id = createOrder(KEYBOARD_ID, 1);

        action(id, "ship")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        getOrder(id).andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @Tag("DEMO-LIFE-004")
    @DisplayName("DEMO-LIFE-004: A pending order is cancelled; status becomes CANCELLED and stock is restored")
    void pendingOrderCancelRestoresStock() throws Exception {
        int before = stockOf(MONITOR_ID);
        long id = createOrder(MONITOR_ID, 2);
        assertThat(stockOf(MONITOR_ID)).isEqualTo(before - 2);

        action(id, "cancel")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        getOrder(id).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(stockOf(MONITOR_ID)).isEqualTo(before);
    }
}
