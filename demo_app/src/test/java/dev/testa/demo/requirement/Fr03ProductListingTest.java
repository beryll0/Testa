package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import dev.testa.demo.product.ProductService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-03")
class Fr03ProductListingTest {
    @Test @Tag("DEMO-PRODUCT-001")
    @DisplayName("DEMO-PRODUCT-001: Product listing returns catalog entries ordered by product ID")
    void productListIsReturnedInIdOrder() {
        ProductRepository repository = mock(ProductRepository.class);
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of(
                new Product(1L, "Keyboard", Money.of("749.90"), 10),
                new Product(2L, "Mouse", Money.of("249.50"), 25),
                new Product(3L, "Monitor", Money.of("4999.00"), 5)));
        var result = new ProductService(repository).list();
        assertThat(result).hasSize(3);
        assertThat(result).extracting("id").containsExactly(1L, 2L, 3L);
        assertThat(result).extracting("name").containsExactly("Keyboard", "Mouse", "Monitor");
    }
}
