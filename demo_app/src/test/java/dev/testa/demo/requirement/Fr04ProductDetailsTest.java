package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.common.NotFoundException;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import dev.testa.demo.product.ProductService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-04")
class Fr04ProductDetailsTest {
    @Test @Tag("DEMO-PRODUCT-002")
    @DisplayName("DEMO-PRODUCT-002: Existing product details are returned")
    void existingProductIsReturned() {
        ProductRepository repository = mock(ProductRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(new Product(1L, "Keyboard", Money.of("749.90"), 10)));
        var result = new ProductService(repository).get(1L);
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("Keyboard");
        assertThat(result.price()).isEqualByComparingTo("749.90");
    }

    @Test @Tag("DEMO-PRODUCT-003")
    @DisplayName("DEMO-PRODUCT-003: Unknown product ID raises PRODUCT_NOT_FOUND")
    void unknownProductRaisesNotFound() {
        ProductRepository repository = mock(ProductRepository.class);
        when(repository.findById(9999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> new ProductService(repository).get(9999L))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("Product not found");
    }
}
