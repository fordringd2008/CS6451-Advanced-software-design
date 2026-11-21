package com.hotel.loyalty.catalog.mapper;

import com.hotel.loyalty.catalog.domain.ProductDO;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice tests for {@link ProductMapper} — real SQL on an in-memory H2 (ported from the monolith's
 * ProductMapperTest, plus the stock-restore query added for saga compensation).
 * Each test inserts its own rows (test_ prefix); @MybatisTest rolls back after each test.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:catalog-mapper-test;DB_CLOSE_DELAY=-1")
class ProductMapperTest {

    @Autowired
    private ProductMapper productMapper;

    private final LocalDateTime now = LocalDateTime.of(2026, 10, 25, 0, 0, 0);

    private ProductDO insertProduct(String pid, int remainingStock) {
        ProductDO product = new ProductDO();
        product.setPid(pid);
        product.setName("test product " + pid);
        product.setImageUrl("http://test/" + pid + ".png");
        product.setTotalPointsRequired(100);
        product.setMinPointsRequired(50);
        product.setTotalStock(10);
        product.setRemainingStock(remainingStock);
        product.setGmtCreate(now);
        product.setGmtModified(now);
        productMapper.insert(product);
        return product;
    }

    @Test
    void testSelectByPid_whenProductExists_shouldReturn() {
        insertProduct("test_p_001", 5);

        ProductDO result = productMapper.selectByPid("test_p_001");

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("test product test_p_001");
        assertThat(result.getRemainingStock()).isEqualTo(5);
    }

    @Test
    void testSelectByPid_whenProductNotExists_shouldReturnNull() {
        assertThat(productMapper.selectByPid("test_not_exist")).isNull();
    }

    @Test
    void testSelectAll_shouldReturnAllProductsIncludingSoldOut() {
        insertProduct("test_p_in", 3);
        insertProduct("test_p_out", 0);

        List<String> pids = productMapper.selectAll().stream().map(ProductDO::getPid).toList();

        assertThat(pids).contains("test_p_in", "test_p_out");
    }

    @Test
    void testSelectAvailable_shouldExcludeSoldOutProducts() {
        insertProduct("test_p_in", 3);
        insertProduct("test_p_out", 0);

        List<String> pids = productMapper.selectAvailable().stream().map(ProductDO::getPid).toList();

        assertThat(pids).contains("test_p_in").doesNotContain("test_p_out");
    }

    @Test
    void testDeductStock_whenStockSufficient_shouldReturnOneAndDeduct() {
        insertProduct("test_p_deduct", 2);

        int rows = productMapper.deductStock("test_p_deduct", 1, now);

        assertThat(rows).isEqualTo(1);
        assertThat(productMapper.selectByPid("test_p_deduct").getRemainingStock()).isEqualTo(1);
    }

    @Test
    void testDeductStock_whenStockInsufficient_shouldReturnZeroAndNotDeduct() {
        insertProduct("test_p_empty", 0);

        int rows = productMapper.deductStock("test_p_empty", 1, now);

        assertThat(rows).isZero();
        assertThat(productMapper.selectByPid("test_p_empty").getRemainingStock()).isZero();
    }

    @Test
    void testRestoreStock_shouldAddBackButNeverExceedTotalStock() {
        insertProduct("test_p_restore", 9);

        productMapper.restoreStock("test_p_restore", 1, now);
        assertThat(productMapper.selectByPid("test_p_restore").getRemainingStock()).isEqualTo(10);

        productMapper.restoreStock("test_p_restore", 1, now);
        assertThat(productMapper.selectByPid("test_p_restore").getRemainingStock()).isEqualTo(10);
    }

    @Test
    void testUpdateAndDeleteByPid_shouldPersistChangesAndRemoveRow() {
        ProductDO product = insertProduct("test_p_upd", 5);
        product.setName("renamed");
        product.setRemainingStock(4);
        product.setGmtModified(now.plusDays(1));

        assertThat(productMapper.updateByPid(product)).isEqualTo(1);
        assertThat(productMapper.selectByPid("test_p_upd").getName()).isEqualTo("renamed");

        assertThat(productMapper.deleteByPid("test_p_upd")).isEqualTo(1);
        assertThat(productMapper.selectByPid("test_p_upd")).isNull();
    }
}
