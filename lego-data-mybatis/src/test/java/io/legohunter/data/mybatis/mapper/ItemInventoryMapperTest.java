package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.ExternalCategory;
import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.ItemInventoryExternalCatalogItem;
import io.legohunter.data.dto.ItemInventorySearchCriteria;
import io.legohunter.data.dto.PriceStatus;
import io.legohunter.data.dto.TransactionItem;
import io.legohunter.data.dto.Transactions;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@MapperIntegrationTest
class ItemInventoryMapperTest extends MapperTestSupport {

    @Test
    void insertUpdateFindsAndUpsert() {
        seedDefaultCondition();
        ExternalCatalogItem externalCatalogItem = insertExternalCatalogItem("uuid-inventory-catalog-item");
        externalServiceCapabilityMapper.insert(externalServiceCapability(2, "CATALOG"));
        ExternalCategory category = externalCategoryMapper.findByExternalServiceIdAndExternalCategoryKey(2, "5").orElseThrow();
        externalCatalogItemCategoryMapper.insert(externalCatalogItemCategory(
                externalCatalogItem.getExternalCatalogItemId(),
                category.getExternalCategoryId()
        ));
        ItemInventory itemInventory = itemInventory("uuid-inventory");

        itemInventoryMapper.insert(itemInventory);
        assertThat(itemInventory.getItemInventoryId()).isNotNull();
        itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(
                itemInventory.getItemInventoryId(),
                externalCatalogItem.getExternalCatalogItemId()
        ));

        itemInventory.setDescription("Updated inventory");
        assertThat(itemInventoryMapper.update(itemInventory)).isEqualTo(1);

        assertThat(itemInventoryMapper.findByItemInventoryId(itemInventory.getItemInventoryId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getDescription()).isEqualTo("Updated inventory");
                    assertThat(found.getPurchasePrice()).isEqualByComparingTo("12.34");
                    assertThat(found.getInventoryStateCode()).isEqualTo("AVAILABLE");
                    assertThat(found.getInventoryStateChangedAt()).isNotNull();
                    assertThat(found.getSaleIntentCode()).isEqualTo("UNDECIDED");
                    assertThat(found.getSaleIntentUpdatedAt()).isNotNull();
                    assertThat(found.getExternalCatalogItems())
                            .hasSize(1)
                            .first()
                            .satisfies(this::assertHydratedCatalogLink);
                });

        ZonedDateTime stateChangedAt = ZonedDateTime.parse("2026-06-16T10:00:00Z");
        assertThat(itemInventoryMapper.updateInventoryState(
                itemInventory.getItemInventoryId(),
                "RESERVED_FOR_ORDER",
                stateChangedAt
        )).isOne();
        assertThat(itemInventoryMapper.findByItemInventoryId(itemInventory.getItemInventoryId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getInventoryStateCode()).isEqualTo("RESERVED_FOR_ORDER");
                    assertThat(found.getInventoryStateChangedAt()).isEqualTo(stateChangedAt);
                });

        ZonedDateTime saleIntentUpdatedAt = ZonedDateTime.parse("2026-06-16T11:00:00Z");
        assertThat(itemInventoryMapper.updateSaleIntent(
                itemInventory.getItemInventoryId(),
                "KEEP",
                saleIntentUpdatedAt,
                "Personal collection"
        )).isOne();
        assertThat(itemInventoryMapper.findByItemInventoryId(itemInventory.getItemInventoryId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getSaleIntentCode()).isEqualTo("KEEP");
                    assertThat(found.getSaleIntentUpdatedAt()).isEqualTo(saleIntentUpdatedAt);
                    assertThat(found.getSaleIntentNote()).isEqualTo("Personal collection");
                });

        assertThat(itemInventoryMapper.findByUuid("uuid-inventory"))
                .hasValueSatisfying(found -> assertThat(found.getItemInventoryId()).isEqualTo(itemInventory.getItemInventoryId()));
        assertThat(itemInventoryMapper.findAll()).hasSize(1);

        itemInventory.setDescription("Upserted inventory");
        itemInventoryMapper.upsert(itemInventory);

        assertThat(itemInventoryMapper.findByUuid("uuid-inventory"))
                .hasValueSatisfying(found -> assertThat(found.getDescription()).isEqualTo("Upserted inventory"));

        assertThat(itemInventoryExternalCatalogItemMapper.delete(
                itemInventory.getItemInventoryId(),
                externalCatalogItem.getExternalCatalogItemId()
        )).isOne();
        assertThat(itemInventoryMapper.delete(itemInventory.getItemInventoryId())).isOne();
        assertThat(itemInventoryMapper.findByUuid("uuid-inventory")).isEmpty();
    }

    @Test
    void priceStatusIsStoredReadAndKeptByEveryWriteThatDoesNotNameIt() {
        // HOMELAB-215: an item says how good its purchase price is. A caller that does not know the status
        // yet gets UNKNOWN on a new item and changes nothing on an existing one.
        seedDefaultCondition();
        ItemInventory unnamed = itemInventory("uuid-no-price-status");
        unnamed.setPurchasePrice(null);
        itemInventoryMapper.insert(unnamed);
        assertThat(itemInventoryMapper.findByUuid("uuid-no-price-status"))
                .hasValueSatisfying(found -> {
                    assertThat(found.getPriceStatusCode()).isEqualTo(PriceStatus.Code.UNKNOWN.code());
                    assertThat(found.getPurchasePrice()).isNull();
                });

        ItemInventory estimated = itemInventory("uuid-estimated-price");
        estimated.setPriceStatusCode(PriceStatus.Code.ESTIMATED.code());
        itemInventoryMapper.insert(estimated);
        ItemInventory read = itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow();
        assertThat(read.getPriceStatusCode()).isEqualTo(PriceStatus.Code.ESTIMATED.code());
        assertThat(read.getPurchasePrice()).isEqualByComparingTo("12.34");

        // Read, change something else, write: the way both services update an item.
        read.setDescription("Changed description");
        itemInventoryMapper.update(read);
        assertThat(itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.ESTIMATED.code());

        // A write that does not name the status keeps it, through update and through upsert.
        read.setPriceStatusCode(null);
        itemInventoryMapper.update(read);
        assertThat(itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.ESTIMATED.code());
        itemInventoryMapper.upsert(read);
        assertThat(itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.ESTIMATED.code());

        // The state and sale intent updates name their own columns only: a sale never changes the status.
        itemInventoryMapper.updateInventoryState(read.getItemInventoryId(), "SOLD", null);
        itemInventoryMapper.updateSaleIntent(read.getItemInventoryId(), "SELLABLE", null, null);
        assertThat(itemInventoryMapper.findByItemInventoryId(read.getItemInventoryId()).orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.ESTIMATED.code());

        // A document turns up: the status changes, through update and through upsert.
        read.setPriceStatusCode(PriceStatus.Code.TRANSACTION_PRICE.code());
        itemInventoryMapper.update(read);
        assertThat(itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.TRANSACTION_PRICE.code());
        read.setPriceStatusCode(PriceStatus.Code.ALLOCATED.code());
        itemInventoryMapper.upsert(read);
        assertThat(itemInventoryMapper.findByUuid("uuid-estimated-price").orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.ALLOCATED.code());

        // A new item written through upsert, with an id of its own, as the migration does.
        ItemInventory withId = itemInventory("uuid-price-status-upsert");
        withId.setItemInventoryId(4322);
        withId.setPriceStatusCode(PriceStatus.Code.CATALOG_PRICE.code());
        itemInventoryMapper.upsert(withId);
        assertThat(itemInventoryMapper.findByItemInventoryId(4322).orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.CATALOG_PRICE.code());
        ItemInventory withIdUnnamed = itemInventory("uuid-price-status-upsert-unnamed");
        withIdUnnamed.setItemInventoryId(4323);
        withIdUnnamed.setPurchasePrice(null);
        itemInventoryMapper.upsert(withIdUnnamed);
        assertThat(itemInventoryMapper.findByItemInventoryId(4323).orElseThrow().getPriceStatusCode())
                .isEqualTo(PriceStatus.Code.UNKNOWN.code());
    }

    @Test
    void boxIndexAndInternalNotesAreStoredReadAndKeptByEveryWrite() {
        // HOMELAB-216: both are optional, and no write of an item that was read first may lose them.
        seedDefaultCondition();
        ItemInventory without = itemInventory("uuid-no-box-place");
        itemInventoryMapper.insert(without);
        assertThat(itemInventoryMapper.findByUuid("uuid-no-box-place"))
                .hasValueSatisfying(found -> {
                    assertThat(found.getBoxIndex()).isNull();
                    assertThat(found.getInternalNotes()).isNull();
                });

        ItemInventory itemInventory = itemInventory("uuid-box-place");
        itemInventory.setBoxIndex(17);
        itemInventory.setInternalNotes("Bought with the red engine");
        itemInventoryMapper.insert(itemInventory);

        ItemInventory read = itemInventoryMapper.findByUuid("uuid-box-place").orElseThrow();
        assertThat(read.getBoxNumber()).isEqualTo(1);
        assertThat(read.getBoxIndex()).isEqualTo(17);
        assertThat(read.getInternalNotes()).isEqualTo("Bought with the red engine");
        assertThat(read.getDescription()).isEqualTo("Inventory uuid-box-place");

        // Read, change something else, write: the way both services update an item.
        read.setDescription("Changed description");
        assertThat(itemInventoryMapper.update(read)).isOne();
        ItemInventory afterUpdate = itemInventoryMapper.findByUuid("uuid-box-place").orElseThrow();
        assertThat(afterUpdate.getBoxIndex()).isEqualTo(17);
        assertThat(afterUpdate.getInternalNotes()).isEqualTo("Bought with the red engine");

        afterUpdate.setSealed(true);
        itemInventoryMapper.upsert(afterUpdate);
        ItemInventory afterUpsert = itemInventoryMapper.findByUuid("uuid-box-place").orElseThrow();
        assertThat(afterUpsert.getBoxIndex()).isEqualTo(17);
        assertThat(afterUpsert.getInternalNotes()).isEqualTo("Bought with the red engine");

        // The state and sale intent updates name their own columns only.
        itemInventoryMapper.updateInventoryState(afterUpsert.getItemInventoryId(), "SOLD", null);
        itemInventoryMapper.updateSaleIntent(afterUpsert.getItemInventoryId(), "KEEP", null, "Personal collection");
        ItemInventory afterStateChanges = itemInventoryMapper.findByItemInventoryId(afterUpsert.getItemInventoryId()).orElseThrow();
        assertThat(afterStateChanges.getBoxIndex()).isEqualTo(17);
        assertThat(afterStateChanges.getInternalNotes()).isEqualTo("Bought with the red engine");

        // Both can be changed and cleared.
        afterStateChanges.setBoxIndex(3);
        afterStateChanges.setInternalNotes(null);
        itemInventoryMapper.update(afterStateChanges);
        assertThat(itemInventoryMapper.findByUuid("uuid-box-place"))
                .hasValueSatisfying(found -> {
                    assertThat(found.getBoxIndex()).isEqualTo(3);
                    assertThat(found.getInternalNotes()).isNull();
                });

        // A new item written through upsert, with an id of its own, carries them too.
        ItemInventory withId = itemInventory("uuid-box-place-upsert");
        withId.setItemInventoryId(4321);
        withId.setBoxIndex(9);
        withId.setInternalNotes("x".repeat(2048));
        itemInventoryMapper.upsert(withId);
        assertThat(itemInventoryMapper.findByItemInventoryId(4321))
                .hasValueSatisfying(found -> {
                    assertThat(found.getBoxIndex()).isEqualTo(9);
                    assertThat(found.getInternalNotes()).hasSize(2048);
                });
    }

    @Test
    void searchFiltersByInventoryCatalogConditionAndTransactionFields() {
        seedDefaultCondition();
        insertTransactionType();
        ExternalCatalogItem externalCatalogItem = insertExternalCatalogItem("6390-1");
        externalServiceCapabilityMapper.insert(externalServiceCapability(2, "CATALOG"));
        ExternalCatalogItem otherCatalogItem = insertExternalCatalogItem("6542-1");
        ItemInventory matching = itemInventory("uuid-search-match");
        matching.setDescription("Main Street complete set");
        matching.setBoxNumber(7);
        matching.setNewOrUsed("U");
        matching.setCompleteness("C");
        matching.setSaleIntentCode("KEEP");
        matching.setInventoryStateCode("AVAILABLE");
        itemInventoryMapper.insert(matching);
        itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(
                matching.getItemInventoryId(),
                externalCatalogItem.getExternalCatalogItemId()
        ));
        Transactions transaction = insertTransaction();
        TransactionItem transactionItem = TransactionItem.builder()
                .transactionId(transaction.getTransactionId())
                .transactionTypeCode("BUY")
                .itemInventoryId(matching.getItemInventoryId())
                .notes("Search item")
                .build();
        transactionItemMapper.insert(transactionItem);

        ItemInventory other = itemInventory("uuid-search-other");
        other.setDescription("Launch seaport");
        other.setBoxNumber(8);
        itemInventoryMapper.insert(other);
        itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(
                other.getItemInventoryId(),
                otherCatalogItem.getExternalCatalogItemId()
        ));

        ItemInventorySearchCriteria criteria = ItemInventorySearchCriteria.builder()
                .itemNumber("6390-1")
                .description("street")
                .boxNumber(7)
                .inventoryStateCode("AVAILABLE")
                .saleIntentCode("KEEP")
                .active(true)
                .newOrUsed("U")
                .completeness("C")
                .itemConditionCode("G")
                .boxConditionCode("G")
                .instructionsConditionCode("G")
                .transactionDateFrom(java.time.LocalDate.parse("2026-01-01"))
                .transactionDateTo(java.time.LocalDate.parse("2026-01-01"))
                .limit(10)
                .offset(0)
                .build();

        assertThat(itemInventoryMapper.search(criteria))
                .extracting(ItemInventory::getUuid)
                .containsExactly("uuid-search-match");
        assertThat(itemInventoryMapper.countSearch(criteria)).isOne();
    }

    @Test
    void searchPagesByItemWhenItemsHaveSeveralCatalogLinks() {
        seedDefaultCondition();
        for (int i = 1; i <= 3; i++) {
            ItemInventory item = itemInventory("uuid-paging-" + i);
            itemInventoryMapper.insert(item);
            itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(
                    item.getItemInventoryId(),
                    insertExternalCatalogItem("paging-primary-" + i).getExternalCatalogItemId()
            ));
            ItemInventoryExternalCatalogItem secondary = itemInventoryExternalCatalogItem(
                    item.getItemInventoryId(),
                    insertExternalCatalogItem("paging-secondary-" + i).getExternalCatalogItemId()
            );
            secondary.setPrimary(false);
            itemInventoryExternalCatalogItemMapper.insert(secondary);
        }

        ItemInventorySearchCriteria firstPage = ItemInventorySearchCriteria.builder().limit(2).offset(0).build();
        assertThat(itemInventoryMapper.search(firstPage))
                .extracting(ItemInventory::getUuid)
                .containsExactlyInAnyOrder("uuid-paging-1", "uuid-paging-2");
        assertThat(itemInventoryMapper.search(firstPage))
                .allSatisfy(item -> assertThat(item.getExternalCatalogItems()).hasSize(2));
        assertThat(itemInventoryMapper.search(ItemInventorySearchCriteria.builder().limit(2).offset(2).build()))
                .extracting(ItemInventory::getUuid)
                .containsExactly("uuid-paging-3");
        assertThat(itemInventoryMapper.countSearch(firstPage)).isEqualTo(3);

        // A search by item number returns the item with all of its links, not only the matching one.
        ItemInventorySearchCriteria bySecondaryNumber = ItemInventorySearchCriteria.builder()
                .itemNumber("paging-secondary-2").limit(10).offset(0).build();
        assertThat(itemInventoryMapper.search(bySecondaryNumber))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.getUuid()).isEqualTo("uuid-paging-2");
                    assertThat(item.getExternalCatalogItems())
                            .extracting(link -> link.getExternalCatalogItem().getExternalItemKey())
                            .containsExactlyInAnyOrder("paging-primary-2", "paging-secondary-2");
                });
        assertThat(itemInventoryMapper.countSearch(bySecondaryNumber)).isOne();
    }

    private void assertHydratedCatalogLink(ItemInventoryExternalCatalogItem link) {
        assertThat(link.getExternalCatalogItem()).isNotNull();
        assertThat(link.getExternalCatalogItem().getExternalItemKey()).isEqualTo("uuid-inventory-catalog-item");
        assertThat(link.getExternalCatalogItem().getExternalService()).isNotNull();
        assertThat(link.getExternalCatalogItem().getExternalService().getServiceCode()).isEqualTo("BRICKLINK");
        assertThat(link.getExternalCatalogItem().getExternalService().getExternalServiceType().getExternalServiceTypeName()).isEqualTo("MARKETPLACE");
        assertThat(link.getExternalCatalogItem().getExternalService().getCapabilities())
                .extracting("capabilityCode")
                .containsExactly("CATALOG");
        assertThat(link.getExternalCatalogItem().getCategories())
                .extracting(ExternalCategory::getExternalCategoryKey)
                .containsExactly("5");
    }
}
