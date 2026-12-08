package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.ExternalCatalogItemCategory;
import io.legohunter.data.dto.ExternalCategory;
import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.ItemInventoryExternalCatalogItem;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperIntegrationTest
class ExternalCatalogMapperTest extends MapperTestSupport {

    @Test
    void externalCategorySupportsBaselineCrudAndUniqueLookup() {
        seedExternalCatalog();
        ExternalCategory category = externalCategory(2, "101", "Parts", null);

        externalCategoryMapper.insert(category);
        category.setCategoryName("Updated Parts");
        externalCategoryMapper.update(category);

        assertThat(externalCategoryMapper.findByExternalCategoryId(category.getExternalCategoryId()))
                .hasValueSatisfying(found -> assertThat(found.getCategoryName()).isEqualTo("Updated Parts"));
        assertThat(externalCategoryMapper.findByExternalServiceIdAndExternalCategoryKey(2, "101"))
                .hasValueSatisfying(found -> assertThat(found.getExternalCategoryId()).isEqualTo(category.getExternalCategoryId()));
        assertThat(externalCategoryMapper.findAll()).extracting(ExternalCategory::getExternalCategoryKey)
                .contains("5", "101");

        category.setCategoryName("Upserted Parts");
        externalCategoryMapper.upsert(category);
        assertThat(externalCategoryMapper.findByExternalCategoryId(category.getExternalCategoryId()))
                .hasValueSatisfying(found -> assertThat(found.getCategoryName()).isEqualTo("Upserted Parts"));

        assertThat(externalCategoryMapper.delete(category.getExternalCategoryId())).isOne();
        assertThat(externalCategoryMapper.findByExternalCategoryId(category.getExternalCategoryId())).isEmpty();
    }

    @Test
    void externalCatalogItemSupportsBaselineCrudAndServiceKeyLookups() {
        seedExternalCatalog();
        externalServiceCapabilityMapper.insert(externalServiceCapability(2, "CATALOG"));
        externalServiceCapabilityMapper.insert(externalServiceCapability(2, "PRICE_GUIDE"));
        ExternalCatalogItem item = externalCatalogItem("3001-1", "123", "Brick 2 x 4", 2);

        externalCatalogItemMapper.insert(item);
        ExternalCategory category = externalCategoryMapper.findByExternalServiceIdAndExternalCategoryKey(2, "5").orElseThrow();
        ExternalCatalogItemCategory itemCategory = externalCatalogItemCategory(
                item.getExternalCatalogItemId(),
                category.getExternalCategoryId()
        );
        externalCatalogItemCategoryMapper.insert(itemCategory);
        item.setItemName("Brick 2 x 4 Updated");
        externalCatalogItemMapper.update(item);

        assertThat(externalCatalogItemMapper.findByExternalCatalogItemId(item.getExternalCatalogItemId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getItemName()).isEqualTo("Brick 2 x 4 Updated");
                    assertThat(found.getExternalService().getServiceCode()).isEqualTo("BRICKLINK");
                    assertThat(found.getExternalService().getExternalServiceType().getExternalServiceTypeName()).isEqualTo("MARKETPLACE");
                    assertThat(found.getExternalService().getCapabilities())
                            .extracting("capabilityCode")
                            .containsExactlyInAnyOrder("CATALOG", "PRICE_GUIDE");
                    assertThat(found.getCategories())
                            .extracting(ExternalCategory::getExternalCategoryKey)
                            .containsExactly("5");
                });
        assertThat(externalCatalogItemMapper.findAllByExternalServiceIdAndExternalItemKey(2, "3001-1")).hasSize(1);
        assertThat(externalCatalogItemMapper.findByExternalServiceIdAndExternalUniqueKey(2, "123")).isPresent();
        assertThat(externalCatalogItemMapper.findAll()).extracting(ExternalCatalogItem::getExternalItemKey).contains("3001-1");

        item.setItemName("Upserted Brick");
        externalCatalogItemMapper.upsert(item);
        assertThat(externalCatalogItemMapper.findByExternalCatalogItemId(item.getExternalCatalogItemId()))
                .hasValueSatisfying(found -> assertThat(found.getItemName()).isEqualTo("Upserted Brick"));

        assertThat(externalCatalogItemCategoryMapper.delete(item.getExternalCatalogItemId(), category.getExternalCategoryId())).isOne();
        assertThat(externalCatalogItemMapper.delete(item.getExternalCatalogItemId())).isOne();
        assertThat(externalCatalogItemMapper.findByExternalCatalogItemId(item.getExternalCatalogItemId())).isEmpty();
    }

    @Test
    void externalCatalogItemCategorySupportsJoinCrud() {
        ExternalCatalogItem item = insertExternalCatalogItem("eicc-1");
        ExternalCategory category = externalCategoryMapper.findByExternalServiceIdAndExternalCategoryKey(2, "5").orElseThrow();
        ExternalCatalogItemCategory join = externalCatalogItemCategory(item.getExternalCatalogItemId(), category.getExternalCategoryId());

        externalCatalogItemCategoryMapper.insert(join);
        join.setPrimary(false);
        externalCatalogItemCategoryMapper.update(join);

        assertThat(externalCatalogItemCategoryMapper.findByExternalCatalogItemIdAndExternalCategoryId(item.getExternalCatalogItemId(), category.getExternalCategoryId()))
                .hasValueSatisfying(found -> assertThat(found.getPrimary()).isFalse());
        assertThat(externalCatalogItemCategoryMapper.findByExternalCatalogItemId(item.getExternalCatalogItemId())).hasSize(1);
        assertThat(externalCatalogItemCategoryMapper.findByExternalCategoryId(category.getExternalCategoryId())).hasSize(1);
        assertThat(externalCatalogItemCategoryMapper.findAll()).hasSize(1);

        join.setPrimary(true);
        externalCatalogItemCategoryMapper.upsert(join);
        assertThat(externalCatalogItemCategoryMapper.findByExternalCatalogItemIdAndExternalCategoryId(item.getExternalCatalogItemId(), category.getExternalCategoryId()))
                .hasValueSatisfying(found -> assertThat(found.getPrimary()).isTrue());

        assertThat(externalCatalogItemCategoryMapper.delete(item.getExternalCatalogItemId(), category.getExternalCategoryId())).isOne();
    }

    @Test
    void itemInventoryExternalCatalogItemSupportsJoinCrud() {
        ExternalCatalogItem item = insertExternalCatalogItem("iieci-1");
        externalServiceCapabilityMapper.insert(externalServiceCapability(2, "CATALOG"));
        ExternalCategory category = externalCategoryMapper.findByExternalServiceIdAndExternalCategoryKey(2, "5").orElseThrow();
        externalCatalogItemCategoryMapper.insert(externalCatalogItemCategory(item.getExternalCatalogItemId(), category.getExternalCategoryId()));
        ItemInventory inventory = insertItemInventory("uuid-iieci");
        ItemInventoryExternalCatalogItem join = itemInventoryExternalCatalogItem(inventory.getItemInventoryId(), item.getExternalCatalogItemId());

        itemInventoryExternalCatalogItemMapper.insert(join);
        join.setPrimary(false);
        itemInventoryExternalCatalogItemMapper.update(join);

        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryIdAndExternalCatalogItemId(inventory.getItemInventoryId(), item.getExternalCatalogItemId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getPrimary()).isFalse();
                    assertThat(found.getExternalCatalogItem()).isNotNull();
                    assertThat(found.getExternalCatalogItem().getExternalItemKey()).isEqualTo("iieci-1");
                    assertThat(found.getExternalCatalogItem().getExternalService()).isNotNull();
                    assertThat(found.getExternalCatalogItem().getExternalService().getServiceCode()).isEqualTo("BRICKLINK");
                    assertThat(found.getExternalCatalogItem().getExternalService().getExternalServiceType().getExternalServiceTypeName()).isEqualTo("MARKETPLACE");
                    assertThat(found.getExternalCatalogItem().getExternalService().getCapabilities())
                            .extracting("capabilityCode")
                            .containsExactly("CATALOG");
                    assertThat(found.getExternalCatalogItem().getCategories())
                            .extracting(ExternalCategory::getExternalCategoryKey)
                            .containsExactly("5");
                });
        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(inventory.getItemInventoryId())).hasSize(1);
        assertThat(itemInventoryExternalCatalogItemMapper.findByExternalCatalogItemId(item.getExternalCatalogItemId())).hasSize(1);
        assertThat(itemInventoryExternalCatalogItemMapper.findAll()).hasSize(1);

        assertThat(itemInventoryExternalCatalogItemMapper.setPrimary(inventory.getItemInventoryId(), item.getExternalCatalogItemId())).isOne();
        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryIdAndExternalCatalogItemId(inventory.getItemInventoryId(), item.getExternalCatalogItemId()))
                .hasValueSatisfying(found -> assertThat(found.getPrimary()).isTrue());
        assertThat(itemInventoryExternalCatalogItemMapper.lockItem(inventory.getItemInventoryId())).isEqualTo(inventory.getItemInventoryId());
        assertThat(itemInventoryExternalCatalogItemMapper.lockItem(-1)).isNull();

        assertThat(itemInventoryExternalCatalogItemMapper.delete(inventory.getItemInventoryId(), item.getExternalCatalogItemId())).isOne();
    }

    @Test
    void theDatabaseAllowsOnePrimaryLinkPerItemAndAnyNumberOfOthers() {
        ItemInventory inventory = insertItemInventory("uuid-one-primary");
        ItemInventory otherInventory = insertItemInventory("uuid-one-primary-other");
        ExternalCatalogItem first = insertExternalCatalogItem("one-primary-1");
        ExternalCatalogItem second = insertExternalCatalogItem("one-primary-2");
        ExternalCatalogItem third = insertExternalCatalogItem("one-primary-3");

        itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(inventory.getItemInventoryId(), first.getExternalCatalogItemId()));
        // The same catalog item may be another item's primary link: the rule is per item.
        itemInventoryExternalCatalogItemMapper.insert(itemInventoryExternalCatalogItem(otherInventory.getItemInventoryId(), first.getExternalCatalogItemId()));

        ItemInventoryExternalCatalogItem secondPrimary = itemInventoryExternalCatalogItem(inventory.getItemInventoryId(), second.getExternalCatalogItemId());
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemMapper.insert(secondPrimary))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);

        for (ExternalCatalogItem other : java.util.List.of(second, third)) {
            ItemInventoryExternalCatalogItem secondary = itemInventoryExternalCatalogItem(inventory.getItemInventoryId(), other.getExternalCatalogItemId());
            secondary.setPrimary(false);
            itemInventoryExternalCatalogItemMapper.insert(secondary);
        }
        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(inventory.getItemInventoryId())).hasSize(3);

        // Promoting a second link while the first is still primary is refused; after clearing, it works.
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemMapper.setPrimary(inventory.getItemInventoryId(), second.getExternalCatalogItemId()))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
        assertThat(itemInventoryExternalCatalogItemMapper.clearPrimary(inventory.getItemInventoryId())).isOne();
        assertThat(itemInventoryExternalCatalogItemMapper.setPrimary(inventory.getItemInventoryId(), second.getExternalCatalogItemId())).isOne();
        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(inventory.getItemInventoryId()))
                .filteredOn(link -> Boolean.TRUE.equals(link.getPrimary()))
                .extracting(ItemInventoryExternalCatalogItem::getExternalCatalogItemId)
                .containsExactly(second.getExternalCatalogItemId());
        assertThat(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(otherInventory.getItemInventoryId()))
                .singleElement()
                .satisfies(link -> assertThat(link.getPrimary()).isTrue());
    }
}
