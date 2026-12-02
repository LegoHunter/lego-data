package io.legohunter.data.dao;

import io.legohunter.data.config.LegoDataDaoConfiguration;
import io.legohunter.data.config.MyBatisV2Configuration;
import io.legohunter.data.dto.BricklinkMarketplaceListing;
import io.legohunter.data.dto.Condition;
import io.legohunter.data.dto.EbayListingItemSpecific;
import io.legohunter.data.dto.EbayMarketplaceListing;
import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.ExternalCatalogItemCategory;
import io.legohunter.data.dto.ExternalCategory;
import io.legohunter.data.dto.ExternalService;
import io.legohunter.data.dto.ExternalServiceCapability;
import io.legohunter.data.dto.ExternalServiceType;
import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.ItemInventoryExternalCatalogItem;
import io.legohunter.data.dto.ItemInventorySaleIntent;
import io.legohunter.data.dto.ItemInventoryState;
import io.legohunter.data.dto.MarketplaceListing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@ExtendWith(SpringExtension.class)
@Import({MyBatisV2Configuration.class, LegoDataDaoConfiguration.class})
@Sql(scripts = {
        "/scripts/db/h2/current_schema.ddl",
        "/scripts/db/h2/marketplace_pricing_schema.ddl",
        "/scripts/db/h2/current_lookup_data.sql"
})
class CurrentDaoIntegrationTest {

    @Autowired ExternalServiceTypeDao externalServiceTypeDao;
    @Autowired ExternalServiceDao externalServiceDao;
    @Autowired ExternalServiceCapabilityDao externalServiceCapabilityDao;
    @Autowired ExternalCategoryDao externalCategoryDao;
    @Autowired ExternalCatalogItemDao externalCatalogItemDao;
    @Autowired ExternalCatalogItemCategoryDao externalCatalogItemCategoryDao;
    @Autowired ItemInventoryDao itemInventoryDao;
    @Autowired ItemInventoryExternalCatalogItemDao itemInventoryExternalCatalogItemDao;
    @Autowired ItemInventorySaleIntentDao itemInventorySaleIntentDao;
    @Autowired ItemInventoryStateDao itemInventoryStateDao;
    @Autowired MarketplaceListingDao marketplaceListingDao;
    @Autowired BricklinkMarketplaceListingDao bricklinkMarketplaceListingDao;
    @Autowired EbayMarketplaceListingDao ebayMarketplaceListingDao;
    @Autowired EbayListingItemSpecificDao ebayListingItemSpecificDao;
    @Autowired ConditionDao conditionDao;

    @Test
    void serviceDaosSupportBaselineCrudAndLookupData() {
        assertThat(externalServiceTypeDao.findAll()).extracting(ExternalServiceType::getExternalServiceTypeName)
                .contains("MARKETPLACE", "AUCTION", "IMAGE_HOSTING");
        assertThat(externalServiceDao.findAll()).extracting(ExternalService::getServiceCode)
                .contains("BRICKLINK", "EBAY", "FLICKR");
        assertThat(externalServiceCapabilityDao.findAll()).extracting(ExternalServiceCapability::getCapabilityCode)
                .contains("CATALOG", "PRICE_GUIDE", "IMAGE_HOSTING");
        assertThat(itemInventoryStateDao.findAll()).extracting(ItemInventoryState::getInventoryStateCode)
                .contains("AVAILABLE", "RESERVED_FOR_ORDER", "SOLD", "REMOVED", "LOST");
        assertThat(itemInventorySaleIntentDao.findAll()).extracting(ItemInventorySaleIntent::getSaleIntentCode)
                .contains("SELLABLE", "KEEP", "UNDECIDED");

        ExternalServiceType serviceType = ExternalServiceType.builder()
                .externalServiceTypeId(100)
                .externalServiceTypeName("UNIT_TEST_SERVICE")
                .externalServiceTypeDescription("Unit test service")
                .build();
        assertThat(externalServiceTypeDao.insert(serviceType)).isSameAs(serviceType);
        serviceType.setExternalServiceTypeDescription("Updated");
        assertThat(externalServiceTypeDao.update(serviceType).getExternalServiceTypeDescription()).isEqualTo("Updated");
        serviceType.setExternalServiceTypeDescription("Upserted");
        assertThat(externalServiceTypeDao.upsert(serviceType).getExternalServiceTypeDescription()).isEqualTo("Upserted");
        assertThat(externalServiceTypeDao.findByExternalServiceTypeId(100)).isPresent();
        assertThat(externalServiceTypeDao.findByExternalServiceTypeName("UNIT_TEST_SERVICE")).isPresent();
        assertThat(externalServiceTypeDao.findExternalServiceTypeById(100)).isPresent();
        assertThat(externalServiceTypeDao.findExternalServiceTypeByName("UNIT_TEST_SERVICE")).isPresent();

        ExternalService service = externalService(100, "UNIT_TEST", "Unit Test", 100);
        assertThat(externalServiceDao.insert(service)).isSameAs(service);
        service.setDisplayName("Unit Test Updated");
        assertThat(externalServiceDao.update(service).getDisplayName()).isEqualTo("Unit Test Updated");
        service.setDisplayName("Unit Test Upserted");
        assertThat(externalServiceDao.upsert(service).getDisplayName()).isEqualTo("Unit Test Upserted");
        assertThat(externalServiceDao.findByExternalServiceId(100)).isPresent();
        assertThat(externalServiceDao.findByServiceCode("UNIT_TEST")).isPresent();
        assertThat(externalServiceDao.findExternalServiceById(100)).isPresent();
        assertThat(externalServiceDao.findExternalServiceByName("UNIT_TEST")).isPresent();

        ExternalServiceCapability capability = ExternalServiceCapability.builder()
                .externalServiceId(100)
                .capabilityCode("UNIT_TEST_CAPABILITY")
                .build();
        assertThat(externalServiceCapabilityDao.insert(capability)).isSameAs(capability);
        assertThat(externalServiceCapabilityDao.update(capability)).isEqualTo(capability);
        assertThat(externalServiceCapabilityDao.upsert(capability)).isEqualTo(capability);
        assertThat(externalServiceCapabilityDao.findByExternalServiceIdAndCapabilityCode(100, "UNIT_TEST_CAPABILITY")).isPresent();
        assertThat(externalServiceCapabilityDao.findByExternalServiceId(100)).hasSize(1);
        assertThat(externalServiceCapabilityDao.findByCapabilityCode("UNIT_TEST_CAPABILITY")).hasSize(1);

        externalServiceCapabilityDao.delete(100, "UNIT_TEST_CAPABILITY");
        externalServiceDao.delete(100);
        externalServiceTypeDao.delete(100);

        ItemInventoryState state = ItemInventoryState.builder()
                .inventoryStateCode("UNIT_TEST_STATE")
                .inventoryStateName("Unit Test State")
                .inventoryStateDescription("Unit test state")
                .active(true)
                .sortOrder(100)
                .build();
        assertThat(itemInventoryStateDao.insert(state)).isSameAs(state);
        state.setInventoryStateDescription("Updated");
        assertThat(itemInventoryStateDao.update(state).getInventoryStateDescription()).isEqualTo("Updated");
        state.setInventoryStateDescription("Upserted");
        assertThat(itemInventoryStateDao.upsert(state).getInventoryStateDescription()).isEqualTo("Upserted");
        assertThat(itemInventoryStateDao.findByInventoryStateCode("UNIT_TEST_STATE")).isPresent();
        itemInventoryStateDao.delete("UNIT_TEST_STATE");

        ItemInventorySaleIntent saleIntent = ItemInventorySaleIntent.builder()
                .saleIntentCode("UNIT_TEST_INTENT")
                .saleIntentName("Unit Test Intent")
                .saleIntentDescription("Unit test intent")
                .active(true)
                .sortOrder(100)
                .build();
        assertThat(itemInventorySaleIntentDao.insert(saleIntent)).isSameAs(saleIntent);
        saleIntent.setSaleIntentDescription("Updated");
        assertThat(itemInventorySaleIntentDao.update(saleIntent).getSaleIntentDescription()).isEqualTo("Updated");
        saleIntent.setSaleIntentDescription("Upserted");
        assertThat(itemInventorySaleIntentDao.upsert(saleIntent).getSaleIntentDescription()).isEqualTo("Upserted");
        assertThat(itemInventorySaleIntentDao.findBySaleIntentCode("UNIT_TEST_INTENT")).isPresent();
        itemInventorySaleIntentDao.delete("UNIT_TEST_INTENT");
    }

    @Test
    void catalogAndInventoryDaosSupportBaselineCrud() {
        ExternalCategory category = ExternalCategory.builder()
                .externalServiceId(2)
                .externalCategoryKey("101")
                .categoryName("Parts")
                .build();
        category = externalCategoryDao.insert(category);
        category.setCategoryName("Updated Parts");
        assertThat(externalCategoryDao.update(category).getCategoryName()).isEqualTo("Updated Parts");
        category.setCategoryName("Upserted Parts");
        assertThat(externalCategoryDao.upsert(category).getCategoryName()).isEqualTo("Upserted Parts");
        ExternalCategory naturalKeyCategory = ExternalCategory.builder()
                .externalServiceId(2)
                .externalCategoryKey("101")
                .categoryName("Natural Key Upserted Parts")
                .build();
        assertThat(externalCategoryDao.upsert(naturalKeyCategory))
                .extracting(ExternalCategory::getExternalCategoryId, ExternalCategory::getCategoryName)
                .containsExactly(category.getExternalCategoryId(), "Natural Key Upserted Parts");
        assertThat(externalCategoryDao.findByExternalCategoryId(category.getExternalCategoryId())).isPresent();
        assertThat(externalCategoryDao.findByExternalServiceIdAndExternalCategoryKey(2, "101")).isPresent();
        assertThat(externalCategoryDao.findAll()).extracting(ExternalCategory::getExternalCategoryKey).contains("101");

        ExternalCatalogItem catalogItem = externalCatalogItem("dao-item-1", "dao-unique-1");
        catalogItem = externalCatalogItemDao.insert(catalogItem);
        catalogItem.setItemName("Updated Catalog Item");
        assertThat(externalCatalogItemDao.update(catalogItem).getItemName()).isEqualTo("Updated Catalog Item");
        catalogItem.setItemName("Upserted Catalog Item");
        assertThat(externalCatalogItemDao.upsert(catalogItem).getItemName()).isEqualTo("Upserted Catalog Item");
        ExternalCatalogItem naturalKeyCatalogItem = externalCatalogItem("dao-item-1", "dao-unique-1");
        naturalKeyCatalogItem.setItemName("Natural Key Upserted Catalog Item");
        assertThat(externalCatalogItemDao.upsert(naturalKeyCatalogItem))
                .extracting(ExternalCatalogItem::getExternalCatalogItemId, ExternalCatalogItem::getItemName)
                .containsExactly(catalogItem.getExternalCatalogItemId(), "Natural Key Upserted Catalog Item");
        assertThat(externalCatalogItemDao.findByExternalCatalogItemId(catalogItem.getExternalCatalogItemId())).isPresent();
        assertThat(externalCatalogItemDao.findByExternalServiceIdAndExternalItemKey(2, "dao-item-1")).isPresent();
        assertThat(externalCatalogItemDao.findByExternalServiceIdAndExternalUniqueKey(2, "dao-unique-1")).isPresent();
        assertThat(externalCatalogItemDao.findAll()).extracting(ExternalCatalogItem::getExternalItemKey).contains("dao-item-1");

        ExternalCatalogItemCategory itemCategory = ExternalCatalogItemCategory.builder()
                .externalCatalogItemId(catalogItem.getExternalCatalogItemId())
                .externalCategoryId(category.getExternalCategoryId())
                .primary(true)
                .build();
        itemCategory = externalCatalogItemCategoryDao.insert(itemCategory);
        itemCategory.setPrimary(false);
        assertThat(externalCatalogItemCategoryDao.update(itemCategory).getPrimary()).isFalse();
        itemCategory.setPrimary(true);
        assertThat(externalCatalogItemCategoryDao.upsert(itemCategory).getPrimary()).isTrue();
        assertThat(externalCatalogItemCategoryDao.findByExternalCatalogItemIdAndExternalCategoryId(catalogItem.getExternalCatalogItemId(), category.getExternalCategoryId())).isPresent();
        assertThat(externalCatalogItemCategoryDao.findByExternalCatalogItemId(catalogItem.getExternalCatalogItemId())).hasSize(1);
        assertThat(externalCatalogItemCategoryDao.findByExternalCategoryId(category.getExternalCategoryId())).hasSize(1);
        assertThat(externalCatalogItemCategoryDao.findAll()).hasSize(1);

        ItemInventory inventory = itemInventory("dao-inventory-1");
        inventory = itemInventoryDao.insert(inventory);
        inventory.setDescription("Updated inventory");
        assertThat(itemInventoryDao.update(inventory).getDescription()).isEqualTo("Updated inventory");
        inventory.setDescription("Upserted inventory");
        assertThat(itemInventoryDao.upsert(inventory).getDescription()).isEqualTo("Upserted inventory");
        ItemInventory naturalKeyInventory = itemInventory("dao-inventory-1");
        naturalKeyInventory.setDescription("Natural Key Upserted inventory");
        assertThat(itemInventoryDao.upsert(naturalKeyInventory))
                .extracting(ItemInventory::getItemInventoryId, ItemInventory::getDescription)
                .containsExactly(inventory.getItemInventoryId(), "Natural Key Upserted inventory");
        assertThat(itemInventoryDao.findByItemInventoryId(inventory.getItemInventoryId())).isPresent();
        assertThat(itemInventoryDao.findByUuid("dao-inventory-1")).isPresent();
        assertThat(itemInventoryDao.findAll()).extracting(ItemInventory::getUuid).contains("dao-inventory-1");
        assertThat(itemInventoryDao.getPrimaryExternalCatalogItem(inventory)).isEmpty();
        assertThat(itemInventoryDao.updateInventoryState(
                inventory.getItemInventoryId(),
                "RESERVED_FOR_ORDER",
                ZonedDateTime.parse("2026-06-16T10:00:00Z")
        ).getInventoryStateCode()).isEqualTo("RESERVED_FOR_ORDER");
        assertThat(itemInventoryDao.updateSaleIntent(
                inventory.getItemInventoryId(),
                "KEEP",
                ZonedDateTime.parse("2026-06-16T11:00:00Z"),
                "Collection hold"
        ).getSaleIntentNote()).isEqualTo("Collection hold");

        ItemInventoryExternalCatalogItem inventoryCatalogItem = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(inventory.getItemInventoryId())
                .externalCatalogItemId(catalogItem.getExternalCatalogItemId())
                .primary(true)
                .build();
        inventoryCatalogItem = itemInventoryExternalCatalogItemDao.insert(inventoryCatalogItem);
        // The item's only primary link cannot be made secondary: the item would have none.
        ItemInventoryExternalCatalogItem demoted = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(inventory.getItemInventoryId())
                .externalCatalogItemId(catalogItem.getExternalCatalogItemId())
                .primary(false)
                .build();
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.update(demoted))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("no primary link");
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.upsert(demoted))
                .isInstanceOf(CatalogLinkRuleException.class);
        assertThat(itemInventoryExternalCatalogItemDao.update(inventoryCatalogItem).getPrimary()).isTrue();
        assertThat(itemInventoryExternalCatalogItemDao.upsert(inventoryCatalogItem).getPrimary()).isTrue();
        Integer externalCatalogItemId = catalogItem.getExternalCatalogItemId();
        assertThat(itemInventoryDao.findByItemInventoryId(inventory.getItemInventoryId()))
                .hasValueSatisfying(found -> assertThat(itemInventoryDao.getPrimaryExternalCatalogItem(found))
                        .map(ExternalCatalogItem::getExternalCatalogItemId)
                        .contains(externalCatalogItemId));
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryIdAndExternalCatalogItemId(inventory.getItemInventoryId(), catalogItem.getExternalCatalogItemId())).isPresent();
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(inventory.getItemInventoryId())).hasSize(1);
        assertThat(itemInventoryExternalCatalogItemDao.findByExternalCatalogItemId(catalogItem.getExternalCatalogItemId())).hasSize(1);
        assertThat(itemInventoryExternalCatalogItemDao.findAll()).hasSize(1);

        // One primary link per item. A second catalog item can only be linked as secondary.
        Integer itemId = inventory.getItemInventoryId();
        Integer firstId = catalogItem.getExternalCatalogItemId();
        Integer secondId = externalCatalogItemDao.insert(externalCatalogItem("dao-item-2", "dao-unique-2")).getExternalCatalogItemId();
        ItemInventoryExternalCatalogItem secondPrimary = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(itemId).externalCatalogItemId(secondId).primary(true).build();
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.insert(secondPrimary))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("already has a primary link");
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.upsert(secondPrimary))
                .isInstanceOf(CatalogLinkRuleException.class);
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(itemId)).hasSize(1);

        assertThat(itemInventoryExternalCatalogItemDao.link(itemId, secondId).getPrimary()).isFalse();
        assertThat(itemInventoryExternalCatalogItemDao.link(itemId, secondId).getPrimary()).isFalse();
        assertThat(itemInventoryExternalCatalogItemDao.link(itemId, firstId).getPrimary()).isTrue();
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(itemId)).hasSize(2);
        assertThat(itemInventoryExternalCatalogItemDao.findPrimaryByItemInventoryId(itemId))
                .map(ItemInventoryExternalCatalogItem::getExternalCatalogItemId).contains(firstId);
        // A secondary link cannot be turned primary by a plain update while another link is primary.
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.update(secondPrimary))
                .isInstanceOf(CatalogLinkRuleException.class);

        // Changing the primary link moves the role: the old primary becomes secondary.
        assertThat(itemInventoryExternalCatalogItemDao.makePrimary(itemId, secondId).getPrimary()).isTrue();
        assertThat(itemInventoryExternalCatalogItemDao.makePrimary(itemId, secondId).getPrimary()).isTrue();
        assertThat(itemInventoryExternalCatalogItemDao.findPrimaryByItemInventoryId(itemId))
                .map(ItemInventoryExternalCatalogItem::getExternalCatalogItemId).contains(secondId);
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryIdAndExternalCatalogItemId(itemId, firstId))
                .hasValueSatisfying(link -> assertThat(link.getPrimary()).isFalse());
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.makePrimary(itemId, -1))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("has no link");

        // The primary link cannot be removed while the item has other links; a secondary one can.
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.delete(itemId, secondId))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("make another link primary first");
        itemInventoryExternalCatalogItemDao.makePrimary(itemId, firstId);
        itemInventoryExternalCatalogItemDao.delete(itemId, secondId);
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(itemId))
                .singleElement()
                .satisfies(link -> {
                    assertThat(link.getExternalCatalogItemId()).isEqualTo(firstId);
                    assertThat(link.getPrimary()).isTrue();
                });

        // A secondary link cannot be an item's first link.
        ItemInventory unlinked = itemInventoryDao.insert(itemInventory("dao-inventory-unlinked"));
        ItemInventoryExternalCatalogItem firstAsSecondary = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(unlinked.getItemInventoryId()).externalCatalogItemId(firstId).primary(false).build();
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.insert(firstAsSecondary))
                .isInstanceOf(CatalogLinkRuleException.class);
        assertThat(itemInventoryExternalCatalogItemDao.findPrimaryByItemInventoryId(unlinked.getItemInventoryId())).isEmpty();
        assertThat(itemInventoryExternalCatalogItemDao.link(unlinked.getItemInventoryId(), firstId).getPrimary()).isTrue();
        itemInventoryExternalCatalogItemDao.delete(unlinked.getItemInventoryId(), firstId);

        itemInventoryExternalCatalogItemDao.delete(inventory.getItemInventoryId(), catalogItem.getExternalCatalogItemId());
        externalCatalogItemCategoryDao.delete(catalogItem.getExternalCatalogItemId(), category.getExternalCategoryId());
        itemInventoryDao.delete(inventory.getItemInventoryId());
        externalCatalogItemDao.delete(catalogItem.getExternalCatalogItemId());
        externalCategoryDao.delete(category.getExternalCategoryId());
    }

    @Test
    void marketplaceDaosSupportBaselineCrud() {
        ExternalCatalogItem catalogItem = externalCatalogItemDao.insert(externalCatalogItem("dao-listing-item", "dao-listing-unique"));
        ItemInventory inventory = itemInventoryDao.insert(itemInventory("dao-listing-inventory"));
        MarketplaceListing listing = marketplaceListing(inventory.getItemInventoryId(), catalogItem.getExternalCatalogItemId(), 2, "DAO-BL-1");

        listing = marketplaceListingDao.insert(listing);
        listing.setTitle("Updated listing");
        assertThat(marketplaceListingDao.update(listing).getTitle()).isEqualTo("Updated listing");
        listing.setTitle("Upserted listing");
        assertThat(marketplaceListingDao.upsert(listing).getTitle()).isEqualTo("Upserted listing");
        MarketplaceListing naturalKeyListing = marketplaceListing(inventory.getItemInventoryId(), catalogItem.getExternalCatalogItemId(), 2, "DAO-BL-1");
        naturalKeyListing.setTitle("Natural Key Upserted listing");
        assertThat(marketplaceListingDao.upsert(naturalKeyListing))
                .extracting(MarketplaceListing::getMarketplaceListingId, MarketplaceListing::getTitle)
                .containsExactly(listing.getMarketplaceListingId(), "Natural Key Upserted listing");
        assertThat(marketplaceListingDao.findByMarketplaceListingId(listing.getMarketplaceListingId())).isPresent();
        assertThat(marketplaceListingDao.findByListingExternalServiceIdAndExternalListingId(2, "DAO-BL-1")).isPresent();
        assertThat(marketplaceListingDao.findByListingExternalServiceIdAndListingStatusCode(2, "ACTIVE", 10))
                .hasSize(1)
                .first()
                .extracting(MarketplaceListing::getExternalListingId)
                .isEqualTo("DAO-BL-1");
        assertThat(marketplaceListingDao.findPricingDecisionCandidatesByListingExternalServiceIdAndListingStatusCode(2, "ACTIVE", 10))
                .hasSize(1)
                .first()
                .extracting(MarketplaceListing::getExternalListingId)
                .isEqualTo("DAO-BL-1");
        assertThat(marketplaceListingDao.findByItemInventoryId(inventory.getItemInventoryId())).hasSize(1);
        assertThat(itemInventoryDao.findMarketplaceListings(inventory))
                .hasSize(1)
                .first()
                .satisfies(this::assertHydratedMarketplaceCatalogItem);
        assertThat(marketplaceListingDao.findAll()).hasSize(1);

        BricklinkMarketplaceListing bricklink = bricklinkMarketplaceListing(listing.getMarketplaceListingId(), 3001);
        assertThat(bricklinkMarketplaceListingDao.insert(bricklink).getBricklinkInventoryId()).isEqualTo(3001);
        bricklink.setLastRemoteQuantity(4);
        assertThat(bricklinkMarketplaceListingDao.update(bricklink).getLastRemoteQuantity()).isEqualTo(4);
        bricklink.setLastRemoteQuantity(5);
        assertThat(bricklinkMarketplaceListingDao.upsert(bricklink).getLastRemoteQuantity()).isEqualTo(5);
        assertThat(bricklinkMarketplaceListingDao.findByMarketplaceListingId(listing.getMarketplaceListingId())).isPresent();
        assertThat(bricklinkMarketplaceListingDao.findByBricklinkInventoryId(3001)).isPresent();
        assertThat(bricklinkMarketplaceListingDao.findAll()).hasSize(1);
        bricklinkMarketplaceListingDao.delete(listing.getMarketplaceListingId());

        MarketplaceListing ebayListing = marketplaceListingDao.insert(marketplaceListing(inventory.getItemInventoryId(), catalogItem.getExternalCatalogItemId(), 3, "DAO-EBAY-1"));
        EbayMarketplaceListing ebay = ebayMarketplaceListing(ebayListing.getMarketplaceListingId(), "dao-ebay-item-1");
        assertThat(ebayMarketplaceListingDao.insert(ebay).getEbayItemId()).isEqualTo("dao-ebay-item-1");
        ebay.setListingFormat("AUCTION");
        assertThat(ebayMarketplaceListingDao.update(ebay).getListingFormat()).isEqualTo("AUCTION");
        ebay.setDuration("DAYS_7");
        assertThat(ebayMarketplaceListingDao.upsert(ebay).getDuration()).isEqualTo("DAYS_7");
        assertThat(ebayMarketplaceListingDao.findByMarketplaceListingId(ebayListing.getMarketplaceListingId())).isPresent();
        assertThat(ebayMarketplaceListingDao.findByEbayItemId("dao-ebay-item-1")).isPresent();
        assertThat(ebayMarketplaceListingDao.findAll()).hasSize(1);

        EbayListingItemSpecific specific = EbayListingItemSpecific.builder()
                .marketplaceListingId(ebayListing.getMarketplaceListingId())
                .name("Brand")
                .value("LEGO")
                .build();
        assertThat(ebayListingItemSpecificDao.insert(specific)).isEqualTo(specific);
        assertThat(ebayListingItemSpecificDao.update(specific)).isEqualTo(specific);
        assertThat(ebayListingItemSpecificDao.upsert(specific)).isEqualTo(specific);
        assertThat(ebayListingItemSpecificDao.findByMarketplaceListingIdAndNameAndValue(ebayListing.getMarketplaceListingId(), "Brand", "LEGO")).isPresent();
        assertThat(ebayListingItemSpecificDao.findByMarketplaceListingId(ebayListing.getMarketplaceListingId())).hasSize(1);
        assertThat(ebayListingItemSpecificDao.findByName("Brand")).hasSize(1);
        assertThat(ebayListingItemSpecificDao.findAll()).hasSize(1);
        ebayListingItemSpecificDao.delete(ebayListing.getMarketplaceListingId(), "Brand", "LEGO");
        ebayMarketplaceListingDao.delete(ebayListing.getMarketplaceListingId());
        marketplaceListingDao.delete(ebayListing.getMarketplaceListingId());
        marketplaceListingDao.delete(listing.getMarketplaceListingId());
    }

    private ExternalService externalService(Integer id, String serviceCode, String displayName, Integer externalServiceTypeId) {
        ExternalService service = new ExternalService();
        service.setExternalServiceId(id);
        service.setServiceCode(serviceCode);
        service.setDisplayName(displayName);
        service.setServiceUrl("https://" + serviceCode.toLowerCase().replace('_', '-') + ".example");
        service.setExternalServiceTypeId(externalServiceTypeId);
        return service;
    }

    @Test
    void catalogItemsOfDifferentItemTypesCanShareAnItemNumber() {
        ExternalCatalogItem set = externalCatalogItem("918-1", null);
        set.setItemTypeCode("S");
        set.setItemName("Space Transport");
        ExternalCatalogItem gear = externalCatalogItem("918-1", null);
        gear.setItemTypeCode("G");
        gear.setItemName("Chevrolet - Tanker BP");

        ExternalCatalogItem storedSet = externalCatalogItemDao.upsert(set);
        ExternalCatalogItem storedGear = externalCatalogItemDao.upsert(gear);

        // The second load of a number does not overwrite the first: each item type keeps its own row.
        assertThat(storedGear.getExternalCatalogItemId()).isNotEqualTo(storedSet.getExternalCatalogItemId());
        assertThat(externalCatalogItemDao.findAllByExternalServiceIdAndExternalItemKey(2, "918-1"))
                .extracting(ExternalCatalogItem::getItemTypeCode, ExternalCatalogItem::getItemName)
                .containsExactly(tuple("G", "Chevrolet - Tanker BP"), tuple("S", "Space Transport"));
        assertThat(externalCatalogItemDao.findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(2, "S", "918-1"))
                .hasValueSatisfying(found -> assertThat(found.getExternalCatalogItemId()).isEqualTo(storedSet.getExternalCatalogItemId()));
        assertThat(externalCatalogItemDao.findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(2, " G ", "918-1"))
                .hasValueSatisfying(found -> assertThat(found.getExternalCatalogItemId()).isEqualTo(storedGear.getExternalCatalogItemId()));
        assertThat(externalCatalogItemDao.findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(2, "B", "918-1")).isEmpty();

        // By number alone nothing says which one is meant.
        assertThatThrownBy(() -> externalCatalogItemDao.findByExternalServiceIdAndExternalItemKey(2, "918-1"))
                .isInstanceOf(AmbiguousCatalogItemException.class)
                .hasMessage("Item number 918-1 is used by more than one item type: G (Chevrolet - Tanker BP); S (Space Transport)");
        assertThatThrownBy(() -> externalCatalogItemDao.findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(2, null, "918-1"))
                .isInstanceOf(AmbiguousCatalogItemException.class);

        // Loading the set again updates the set's row and leaves the gear item alone.
        ExternalCatalogItem renamedSet = externalCatalogItem("918-1", null);
        renamedSet.setItemTypeCode("S");
        renamedSet.setItemName("Space Transport (renamed)");
        assertThat(externalCatalogItemDao.upsert(renamedSet))
                .extracting(ExternalCatalogItem::getExternalCatalogItemId, ExternalCatalogItem::getItemName)
                .containsExactly(storedSet.getExternalCatalogItemId(), "Space Transport (renamed)");
        assertThat(externalCatalogItemDao.findByExternalCatalogItemId(storedGear.getExternalCatalogItemId()))
                .hasValueSatisfying(found -> assertThat(found.getItemName()).isEqualTo("Chevrolet - Tanker BP"));
    }

    @Test
    void catalogItemNotSeenInTheNewestLoadOfItsTypeIsNoLongerListed() {
        ZonedDateTime november = ZonedDateTime.parse("2026-11-08T10:00:00Z");
        ZonedDateTime december = ZonedDateTime.parse("2026-12-01T10:00:00Z");
        ExternalCatalogItem ferry = gear("ferry", november);
        ExternalCatalogItem crane = gear("crane", november);
        ExternalCatalogItem neverLoaded = gear("old", null);
        ExternalCatalogItem set = externalCatalogItem("918-1", null);
        Integer ferryId = externalCatalogItemDao.upsert(ferry).getExternalCatalogItemId();
        Integer craneId = externalCatalogItemDao.upsert(crane).getExternalCatalogItemId();
        Integer neverLoadedId = externalCatalogItemDao.upsert(neverLoaded).getExternalCatalogItemId();
        Integer setId = externalCatalogItemDao.upsert(set).getExternalCatalogItemId();

        // No load is recorded yet: nothing is known to be gone.
        assertThat(noLongerListed(ferryId, craneId, neverLoadedId, setId)).containsExactly(false, false, false, false);
        int goneBefore = externalCatalogItemDao.countNoLongerListed(2, "G");
        assertThat(goneBefore).isZero();

        // The November load is recorded: the row no load ever carried is gone, the two it carried are not.
        externalCatalogItemDao.recordCatalogLoad(2, "G", november);
        assertThat(noLongerListed(ferryId, craneId, neverLoadedId, setId)).containsExactly(false, false, true, false);
        int goneAfterNovember = externalCatalogItemDao.countNoLongerListed(2, "G");
        assertThat(goneAfterNovember).isGreaterThanOrEqualTo(1);

        // The December load carries the crane and a new number, not the ferry.
        externalCatalogItemDao.upsert(gear("crane", december));
        Integer newNumberId = externalCatalogItemDao.upsert(gear("330", december)).getExternalCatalogItemId();
        // Until the load is recorded as read to its end, nothing changes.
        assertThat(noLongerListed(ferryId, craneId, newNumberId)).containsExactly(false, false, false);
        externalCatalogItemDao.recordCatalogLoad(2, "G", december);
        assertThat(noLongerListed(ferryId, craneId, newNumberId, setId)).containsExactly(true, false, false, false);
        // The ferry joins the rows that are gone; a type without a recorded load counts none.
        assertThat(externalCatalogItemDao.countNoLongerListed(2, "G")).isEqualTo(goneAfterNovember + 1);
        assertThat(externalCatalogItemDao.countNoLongerListed(2, "S")).isZero();
        assertThat(externalCatalogItemDao.findByExternalCatalogItemId(craneId).orElseThrow().getLastSeenAt().toInstant())
                .isEqualTo(december.toInstant());

        // An older load recorded late does not replace the newer one.
        externalCatalogItemDao.recordCatalogLoad(2, "G", november);
        assertThat(externalCatalogItemDao.findLastCatalogLoad(2, "G").orElseThrow().toInstant()).isEqualTo(december.toInstant());
        assertThat(externalCatalogItemDao.findLastCatalogLoad(2, "SET")).isEmpty();

        assertThat(externalCatalogItemDao.countByExternalServiceIdAndItemTypeCode(2, "G")).isEqualTo(4);
        assertThat(externalCatalogItemDao.countByExternalServiceIdAndItemTypeCode(2, "B")).isZero();

        // A writer that is not a catalog load leaves last_seen_at alone.
        externalCatalogItemDao.upsert(gear("crane", null));
        assertThat(noLongerListed(craneId)).containsExactly(false);

        // The flag is the same through an item's links.
        ItemInventory inventory = itemInventoryDao.insert(itemInventory("no-longer-listed-uuid"));
        itemInventoryExternalCatalogItemDao.link(inventory.getItemInventoryId(), setId);
        itemInventoryExternalCatalogItemDao.link(inventory.getItemInventoryId(), ferryId);
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(inventory.getItemInventoryId()))
                .extracting(link -> link.getExternalCatalogItem().getExternalItemKey(),
                        link -> link.getExternalCatalogItem().getNoLongerListed())
                .containsExactlyInAnyOrder(tuple("918-1", false), tuple("ferry", true));
        assertThat(itemInventoryDao.findByItemInventoryId(inventory.getItemInventoryId()).orElseThrow().getExternalCatalogItems())
                .extracting(link -> link.getExternalCatalogItem().getExternalItemKey(),
                        link -> link.getExternalCatalogItem().getNoLongerListed())
                .containsExactlyInAnyOrder(tuple("918-1", false), tuple("ferry", true));
    }

    @Test
    void aSecondaryLinkCanBeReplacedAndThePrimaryLinkCannot() {
        Integer primaryId = externalCatalogItemDao.upsert(externalCatalogItem("330-ferry-1957", null)).getExternalCatalogItemId();
        Integer oldId = externalCatalogItemDao.upsert(gear("ferry", null)).getExternalCatalogItemId();
        Integer newId = externalCatalogItemDao.upsert(gear("330", null)).getExternalCatalogItemId();
        Integer itemId = itemInventoryDao.insert(itemInventory("replace-link-uuid")).getItemInventoryId();
        itemInventoryExternalCatalogItemDao.link(itemId, primaryId);
        itemInventoryExternalCatalogItemDao.link(itemId, oldId);

        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.replaceSecondary(itemId, primaryId, newId))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("only a secondary link can be replaced");
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.replaceSecondary(itemId, newId, oldId))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("has no link to catalog item");
        assertThatThrownBy(() -> itemInventoryExternalCatalogItemDao.replaceSecondary(itemId, oldId, primaryId))
                .isInstanceOf(CatalogLinkRuleException.class)
                .hasMessageContaining("is already linked to catalog item");

        ItemInventoryExternalCatalogItem replaced = itemInventoryExternalCatalogItemDao.replaceSecondary(itemId, oldId, newId);

        assertThat(replaced.getPrimary()).isFalse();
        assertThat(replaced.getExternalCatalogItem().getExternalItemKey()).isEqualTo("330");
        assertThat(itemInventoryExternalCatalogItemDao.findByItemInventoryId(itemId))
                .extracting(ItemInventoryExternalCatalogItem::getExternalCatalogItemId, ItemInventoryExternalCatalogItem::getPrimary)
                .containsExactlyInAnyOrder(tuple(primaryId, true), tuple(newId, false));
    }

    private java.util.List<Boolean> noLongerListed(Integer... externalCatalogItemIds) {
        return java.util.Arrays.stream(externalCatalogItemIds)
                .map(id -> externalCatalogItemDao.findByExternalCatalogItemId(id).orElseThrow().getNoLongerListed())
                .toList();
    }

    private ExternalCatalogItem gear(String itemKey, ZonedDateTime lastSeenAt) {
        ExternalCatalogItem gear = externalCatalogItem(itemKey, null);
        gear.setItemTypeCode("G");
        gear.setLastSeenAt(lastSeenAt);
        return gear;
    }

    private ExternalCatalogItem externalCatalogItem(String itemKey, String uniqueKey) {
        return ExternalCatalogItem.builder()
                .externalServiceId(2)
                .externalItemKey(itemKey)
                .externalUniqueKey(uniqueKey)
                .itemName("Catalog Item")
                .itemTypeCode("SET")
                .itemUrl("https://catalog.example/" + itemKey)
                .yearReleased(2026)
                .build();
    }

    private ItemInventory itemInventory(String uuid) {
        seedDefaultCondition();
        ItemInventory itemInventory = new ItemInventory();
        itemInventory.setUuid(uuid);
        itemInventory.setBoxNumber(1);
        itemInventory.setPurchasePrice(new BigDecimal("12.34"));
        itemInventory.setDescription("Inventory " + uuid);
        itemInventory.setActive(true);
        itemInventory.setForSale(false);
        itemInventory.setNewOrUsed("USED");
        itemInventory.setCompleteness("COMPLETE");
        itemInventory.setItemConditionId(1);
        itemInventory.setBoxConditionId(1);
        itemInventory.setInstructionsConditionId(1);
        itemInventory.setSealed(false);
        itemInventory.setBuiltOnce(true);
        return itemInventory;
    }

    private MarketplaceListing marketplaceListing(Integer itemInventoryId, Integer externalCatalogItemId, Integer serviceId, String externalListingId) {
        return MarketplaceListing.builder()
                .itemInventoryId(itemInventoryId)
                .listingExternalServiceId(serviceId)
                .externalCatalogItemId(externalCatalogItemId)
                .externalListingId(externalListingId)
                .externalListingUrl("https://market.example/" + externalListingId)
                .listingStatusCode("ACTIVE")
                .title("Listing " + externalListingId)
                .description("Description")
                .privateNotes("Notes")
                .unitPrice(new BigDecimal("19.99"))
                .currencyCode("USD")
                .fixedPrice(true)
                .build();
    }

    private void assertHydratedMarketplaceCatalogItem(MarketplaceListing listing) {
        assertThat(listing.getExternalCatalogItem()).isNotNull();
        assertThat(listing.getExternalCatalogItem().getExternalItemKey()).isEqualTo("dao-listing-item");
        assertThat(listing.getExternalCatalogItem().getExternalService()).isNotNull();
        assertThat(listing.getExternalCatalogItem().getExternalService().getServiceCode()).isEqualTo("BRICKLINK");
        assertThat(listing.getExternalCatalogItem().getExternalService().getExternalServiceType()).isNotNull();
        assertThat(listing.getExternalCatalogItem().getExternalService().getExternalServiceType().getExternalServiceTypeName()).isEqualTo("MARKETPLACE");
        assertThat(listing.getExternalCatalogItem().getExternalService().getCapabilities())
                .extracting(ExternalServiceCapability::getCapabilityCode)
                .contains("CATALOG", "MARKETPLACE_LISTING", "PRICE_GUIDE");
    }

    private BricklinkMarketplaceListing bricklinkMarketplaceListing(Integer marketplaceListingId, Integer bricklinkInventoryId) {
        return BricklinkMarketplaceListing.builder()
                .marketplaceListingId(marketplaceListingId)
                .bricklinkInventoryId(bricklinkInventoryId)
                .bricklinkInventoryStatusCode("Y")
                .bricklinkDateCreated(ZonedDateTime.parse("2026-01-01T00:00:00Z"))
                .colorId(1)
                .colorName("Blue")
                .bulk(1)
                .isRetain(false)
                .isStockRoom(false)
                .saleRate(10)
                .lastRemoteQuantity(1)
                .build();
    }

    private EbayMarketplaceListing ebayMarketplaceListing(Integer marketplaceListingId, String ebayItemId) {
        return EbayMarketplaceListing.builder()
                .marketplaceListingId(marketplaceListingId)
                .ebayItemId(ebayItemId)
                .ebayCategoryId("19006")
                .conditionId("1000")
                .conditionDescriptorFields("{}")
                .listingFormat("FIXED_PRICE")
                .duration("GTC")
                .shippingPolicyId("ship-1")
                .paymentPolicyId("pay-1")
                .returnPolicyId("return-1")
                .build();
    }

    private void seedDefaultCondition() {
        conditionDao.findConditionById(1)
                .orElseGet(() -> {
                    Condition condition = Condition.builder()
                            .conditionId(1)
                            .conditionCode("G")
                            .conditionDescription("Good")
                            .conditionText("Good")
                            .build();
                    conditionDao.insert(condition);
                    return condition;
                });
    }

    @EnableAutoConfiguration
    @Configuration
    @PropertySource("application.properties")
    static class TestConfiguration {
    }
}
