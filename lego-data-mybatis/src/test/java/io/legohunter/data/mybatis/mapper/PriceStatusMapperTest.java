package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.PriceStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@MapperIntegrationTest
class PriceStatusMapperTest extends MapperTestSupport {

    @Test
    void insertUpdateFindByCodeFindAllAndDelete() {
        PriceStatus status = PriceStatus.builder()
                .priceStatusCode(PriceStatus.Code.TRANSACTION_PRICE.code())
                .priceStatusName("Transaction Price")
                .priceStatusDescription("From a document")
                .build();

        priceStatusMapper.insert(status);
        status.setPriceStatusDescription("From a document or the owner's own record");
        priceStatusMapper.update(status);

        assertThat(priceStatusMapper.findByPriceStatusCode(PriceStatus.Code.TRANSACTION_PRICE.code()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getPriceStatusName()).isEqualTo("Transaction Price");
                    assertThat(found.getPriceStatusDescription()).isEqualTo("From a document or the owner's own record");
                });
        assertThat(priceStatusMapper.findByPriceStatusCode(PriceStatus.Code.UNKNOWN.code())).isEmpty();
        assertThat(priceStatusMapper.findAll()).extracting(PriceStatus::getPriceStatusCode)
                .containsExactly(PriceStatus.Code.TRANSACTION_PRICE.code());

        assertThat(priceStatusMapper.delete(PriceStatus.Code.TRANSACTION_PRICE.code())).isOne();
        assertThat(priceStatusMapper.findAll()).isEmpty();
    }
}
