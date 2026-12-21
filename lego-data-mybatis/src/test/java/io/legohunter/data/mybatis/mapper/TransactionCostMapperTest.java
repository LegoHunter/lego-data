package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.CostType;
import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.TransactionCost;
import io.legohunter.data.dto.TransactionItem;
import io.legohunter.data.dto.TransactionItemCost;
import io.legohunter.data.dto.Transactions;
import io.legohunter.data.enums.CurrencyCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@MapperIntegrationTest
class TransactionCostMapperTest extends MapperTestSupport {

    @Test
    void aCostInACurrencyThatNoLongerExistsIsStoredAndReadBack() {
        Transactions transaction = insertTransaction();
        costTypeMapper.insert(CostType.builder()
                .costTypeCode("SHIPPING")
                .costTypeName("Shipping")
                .costTypeDescription("Shipping")
                .build());
        TransactionCost shippingInMarks = TransactionCost.builder()
                .transactionId(transaction.getTransactionId())
                .costTypeCode("SHIPPING")
                .currencyCode(CurrencyCode.DEM)
                .amount(15.00)
                .build();

        transactionCostMapper.insert(shippingInMarks);

        assertThat(transactionCostMapper.findById(shippingInMarks.getTransactionCostId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getCurrencyCode()).isEqualTo(CurrencyCode.DEM);
                    assertThat(found.getAmount()).isEqualTo(15.00);
                });
    }

    @Test
    void insertMigrateUpdateDeleteFindByIdFindByTransactionAndFindAll() {
        Transactions transaction = insertTransaction();
        costTypeMapper.insert(CostType.builder()
                .costTypeCode("SHIP")
                .costTypeName("Shipping")
                .costTypeDescription("Shipping")
                .build());
        TransactionCost transactionCost = TransactionCost.builder()
                .transactionId(transaction.getTransactionId())
                .costTypeCode("SHIP")
                .currencyCode(CurrencyCode.USD)
                .amount(5.25)
                .notes("Cost")
                .build();

        transactionCostMapper.insert(transactionCost);
        transactionCost.setAmount(6.50);
        transactionCostMapper.update(transactionCost);

        assertThat(transactionCostMapper.findById(transactionCost.getTransactionCostId()))
                .hasValueSatisfying(found -> assertThat(found.getAmount()).isEqualTo(6.50));
        assertThat(transactionCostMapper.findByTransactionId(transaction.getTransactionId()))
                .extracting(TransactionCost::getTransactionCostId)
                .containsExactly(transactionCost.getTransactionCostId());
        assertThat(transactionCostMapper.findByTransactionIdAndCostTypeCode(transaction.getTransactionId(), "SHIP")).hasSize(1);
        assertThat(transactionCostMapper.findAll()).hasSize(1);

        transactionCostMapper.delete(transactionCost.getTransactionCostId());
        assertThat(transactionCostMapper.findById(transactionCost.getTransactionCostId())).isEmpty();

        TransactionCost migratedCost = TransactionCost.builder()
                .transactionCostId(10L)
                .transactionId(transaction.getTransactionId())
                .costTypeCode("SHIP")
                .currencyCode(CurrencyCode.USD)
                .amount(4.25)
                .notes("Migrated cost")
                .build();
        transactionCostMapper.migrate(migratedCost);
        transactionCostMapper.deleteTransactionCosts(transaction.getTransactionId());

        assertThat(transactionCostMapper.findAll()).isEmpty();
    }

    @Test
    void aCostTypeCodeOfFifteenCharactersIsStoredAndReadOnATransactionAndOnALine() {
        // HOMELAB-209: MARKETPLACE_FEE is the longest code so far. cost_type_code holds 30 characters.
        String code = "MARKETPLACE_FEE";
        assertThat(code).hasSize(15);
        Transactions transaction = insertTransaction();
        costTypeMapper.insert(CostType.builder()
                .costTypeCode(code)
                .costTypeName("Marketplace Fee")
                .costTypeDescription("The fee a marketplace charges on a sale")
                .build());
        assertThat(costTypeMapper.findAll()).extracting(CostType::getCostTypeCode).containsExactly(code);

        TransactionCost transactionCost = TransactionCost.builder()
                .transactionId(transaction.getTransactionId())
                .costTypeCode(code)
                .currencyCode(CurrencyCode.USD)
                .amount(3.87)
                .build();
        transactionCostMapper.insert(transactionCost);
        assertThat(transactionCostMapper.findById(transactionCost.getTransactionCostId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getCostTypeCode()).isEqualTo(code);
                    assertThat(found.getAmount()).isEqualTo(3.87);
                });
        assertThat(transactionCostMapper.findByTransactionIdAndCostTypeCode(transaction.getTransactionId(), code)).hasSize(1);

        insertTransactionType();
        ItemInventory itemInventory = insertItemInventory("uuid-long-cost-type-code");
        TransactionItem transactionItem = TransactionItem.builder()
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .build();
        transactionItemMapper.insert(transactionItem);
        TransactionItemCost itemCost = TransactionItemCost.builder()
                .transactionItemId(transactionItem.getTransactionItemId())
                .costTypeCode(code)
                .currencyCode("USD")
                .amount(1.25)
                .build();
        transactionItemCostMapper.insert(itemCost);
        assertThat(transactionItemCostMapper.findByTransactionItemId(transactionItem.getTransactionItemId()))
                .extracting(TransactionItemCost::getCostTypeCode)
                .containsExactly(code);
    }
}
