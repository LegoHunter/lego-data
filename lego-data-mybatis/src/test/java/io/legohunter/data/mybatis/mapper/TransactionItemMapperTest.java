package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.PriceStatus;
import io.legohunter.data.dto.TransactionItem;
import io.legohunter.data.dto.Transactions;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@MapperIntegrationTest
class TransactionItemMapperTest extends MapperTestSupport {

    @Test
    void insertMigrateUpdateDeleteFindByIdAndFindAll() {
        Transactions transaction = insertTransaction();
        insertTransactionType();
        ItemInventory itemInventory = insertItemInventory("uuid-transaction-item");
        TransactionItem transactionItem = TransactionItem.builder()
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .notes("Item")
                .build();

        transactionItemMapper.insert(transactionItem);
        transactionItem.setNotes("Updated item");
        transactionItemMapper.update(transactionItem);

        assertThat(transactionItemMapper.findById(transactionItem.getTransactionItemId()))
                .hasValueSatisfying(found -> assertThat(found.getNotes()).isEqualTo("Updated item"));
        assertThat(transactionItemMapper.findByTransactionId(transaction.getTransactionId()))
                .extracting(TransactionItem::getTransactionItemId)
                .containsExactly(transactionItem.getTransactionItemId());
        assertThat(transactionItemMapper.findByItemInventoryId(itemInventory.getItemInventoryId()))
                .extracting(TransactionItem::getTransactionItemId)
                .containsExactly(transactionItem.getTransactionItemId());
        assertThat(transactionItemMapper.findAll()).hasSize(1);

        TransactionItem migratedItem = TransactionItem.builder()
                .transactionItemId(10L)
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .notes("Migrated item")
                .build();
        transactionItemMapper.migrate(migratedItem);
        transactionItemMapper.delete(migratedItem);

        assertThat(transactionItemMapper.findById(10L)).isEmpty();
    }

    @Test
    void priceStatusIsStoredReadAndKeptByAWriteThatDoesNotNameIt() {
        // HOMELAB-215: a line says how good its price is. A caller that does not know the status yet
        // gets TRANSACTION_PRICE on a new line and changes nothing on an existing one.
        Transactions transaction = insertTransaction();
        insertTransactionType();
        ItemInventory itemInventory = insertItemInventory("uuid-line-price-status");

        TransactionItem unnamed = TransactionItem.builder()
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .notes("No status named")
                .build();
        transactionItemMapper.insert(unnamed);
        TransactionItem readUnnamed = transactionItemMapper.findById(unnamed.getTransactionItemId()).orElseThrow();
        assertThat(readUnnamed.getPriceStatusCode()).isEqualTo(PriceStatus.Code.TRANSACTION_PRICE.code());
        assertThat(readUnnamed.getNotes()).isEqualTo("No status named");
        assertThat(readUnnamed.getItemInventoryId()).isEqualTo(itemInventory.getItemInventoryId());

        TransactionItem unsplit = TransactionItem.builder()
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .priceStatusCode(PriceStatus.Code.UNSPLIT.code())
                .build();
        transactionItemMapper.insert(unsplit);
        assertThat(transactionItemMapper.findByTransactionId(transaction.getTransactionId()))
                .extracting(TransactionItem::getPriceStatusCode)
                .containsExactly(PriceStatus.Code.TRANSACTION_PRICE.code(), PriceStatus.Code.UNSPLIT.code());
        assertThat(transactionItemMapper.findByItemInventoryId(itemInventory.getItemInventoryId()))
                .extracting(TransactionItem::getPriceStatusCode)
                .containsExactly(PriceStatus.Code.TRANSACTION_PRICE.code(), PriceStatus.Code.UNSPLIT.code());
        assertThat(transactionItemMapper.findAll()).extracting(TransactionItem::getPriceStatusCode)
                .containsExactlyInAnyOrder(PriceStatus.Code.TRANSACTION_PRICE.code(), PriceStatus.Code.UNSPLIT.code());

        // An update that does not name the status keeps it.
        unsplit.setPriceStatusCode(null);
        unsplit.setNotes("Notes changed");
        transactionItemMapper.update(unsplit);
        assertThat(transactionItemMapper.findById(unsplit.getTransactionItemId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getPriceStatusCode()).isEqualTo(PriceStatus.Code.UNSPLIT.code());
                    assertThat(found.getNotes()).isEqualTo("Notes changed");
                });

        // The owner splits the lot: the status changes.
        unsplit.setPriceStatusCode(PriceStatus.Code.ALLOCATED.code());
        transactionItemMapper.update(unsplit);
        assertThat(transactionItemMapper.findById(unsplit.getTransactionItemId()))
                .hasValueSatisfying(found -> assertThat(found.getPriceStatusCode()).isEqualTo(PriceStatus.Code.ALLOCATED.code()));

        // A row written with its own id, as the migration does, carries its status too.
        TransactionItem migrated = TransactionItem.builder()
                .transactionItemId(77L)
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(itemInventory.getItemInventoryId())
                .priceStatusCode(PriceStatus.Code.UNKNOWN.code())
                .build();
        transactionItemMapper.migrate(migrated);
        assertThat(transactionItemMapper.findById(77L))
                .hasValueSatisfying(found -> assertThat(found.getPriceStatusCode()).isEqualTo(PriceStatus.Code.UNKNOWN.code()));
    }
}
