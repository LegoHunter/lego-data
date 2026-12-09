package io.legohunter.data.dao;

import io.legohunter.data.config.LegoDataDaoConfiguration;
import io.legohunter.data.config.MyBatisV2Configuration;
import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.ExternalCatalogItemCategory;
import io.legohunter.data.dto.ExternalCategory;
import io.legohunter.data.dto.ExternalService;
import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.LegoWoodenToyBricklinkCandidate;
import io.legohunter.data.dto.LegoWoodenToyBricklinkPair;
import io.legohunter.data.dto.LegoWoodenToyCatalogItem;
import io.legohunter.data.dto.LegoWoodenToyOwnedBricklinkLink;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Owner-confirmed pairs of a wooden toys entry and a BrickLink item, and the number rule beside them. */
@ExtendWith(SpringExtension.class)
@Import({MyBatisV2Configuration.class, LegoDataDaoConfiguration.class})
@Sql(scripts = {
        "/scripts/db/h2/current_schema.ddl",
        "/scripts/db/h2/current_lookup_data.sql"
})
class LegoWoodenToyBricklinkPairDaoTest {
    private static final int LEGO = ExternalService.Service.LEGO.getExternalServiceId();
    private static final int BRICKLINK = ExternalService.Service.BRICKLINK.getExternalServiceId();
    private static final ZonedDateTime LOAD = ZonedDateTime.of(2026, 12, 2, 14, 30, 55, 0, ZoneOffset.UTC);

    @Autowired ExternalCatalogItemDao externalCatalogItemDao;
    @Autowired ExternalCategoryDao externalCategoryDao;
    @Autowired ExternalCatalogItemCategoryDao externalCatalogItemCategoryDao;
    @Autowired LegoWoodenToyCatalogDao legoWoodenToyCatalogDao;
    @Autowired LegoWoodenToyBricklinkPairDao pairDao;
    @Autowired ItemInventoryDao itemInventoryDao;
    @Autowired ItemInventoryExternalCatalogItemDao itemInventoryExternalCatalogItemDao;

    private ExternalCategory toyEarly;
    private ExternalCategory otherCategory;

    @BeforeEach
    void categories() {
        toyEarly = externalCategoryDao.insert(ExternalCategory.builder().externalServiceId(BRICKLINK)
                .externalCategoryKey(LegoWoodenToyBricklinkPairDao.BRICKLINK_TOY_EARLY_CATEGORY_KEY)
                .categoryName("Toy, Early").build());
        otherCategory = externalCategoryDao.insert(ExternalCategory.builder().externalServiceId(BRICKLINK)
                .externalCategoryKey("9").categoryName("Gear, Other").build());
    }

    @Test
    void pairsAreManyToManyAndCarryBothSidesAndTheNote() {
        int train410 = wooden("410-train-1943", "410", "Train", "1943");
        int tram = wooden("412-tram-with-trailer-1948", "412", "Tram with Trailer", "1948");
        int tramTrailer = wooden("412-2-tram-trailer-1955", "412/2", "Tram Trailer", "1955");
        int pulltrain = bricklinkGear("pulltrain", "Wooden Pull-Along - Train", 1935, toyEarly);
        int pulltrain11 = bricklinkGear("pulltrain11", "Wooden Pull-Along - Train", null, toyEarly);
        int pulltram = bricklinkGear("pulltram", "Wooden Pull-Along - Tram", null, toyEarly);

        LegoWoodenToyBricklinkPair first = pairDao.insertPair(train410, pulltrain, "the 1946 Fut-Fut version");
        pairDao.insertPair(train410, pulltrain11, null);
        pairDao.insertPair(tram, pulltram, "hollow or solid, both fall under 412");
        pairDao.insertPair(tramTrailer, pulltram, null);

        assertThat(first.getLegoWoodenToyBricklinkPairId()).isNotNull();
        assertThat(first.getConfirmedAt()).isNotNull();
        assertThat(first.getWoodenToyKey()).isEqualTo("410-train-1943");
        assertThat(first.getWoodenToyProductNumber()).isEqualTo("410");
        assertThat(first.getWoodenToyLaunchYearText()).isEqualTo("1943");
        assertThat(first.getBricklinkItemNumber()).isEqualTo("pulltrain");
        assertThat(first.getBricklinkItemTypeCode()).isEqualTo("G");
        assertThat(first.getBricklinkYearReleased()).isEqualTo(1935);
        assertThat(first.getBricklinkNoLongerListed()).isFalse();
        assertThat(first.getNote()).isEqualTo("the 1946 Fut-Fut version");

        assertThat(pairDao.findPairs(train410)).extracting(LegoWoodenToyBricklinkPair::getBricklinkItemNumber)
                .containsExactly("pulltrain", "pulltrain11");
        assertThat(pairDao.findAllPairs())
                .extracting(LegoWoodenToyBricklinkPair::getWoodenToyKey, LegoWoodenToyBricklinkPair::getBricklinkItemNumber)
                .containsExactlyInAnyOrder(Tuple.tuple("410-train-1943", "pulltrain"),
                        Tuple.tuple("410-train-1943", "pulltrain11"),
                        Tuple.tuple("412-tram-with-trailer-1948", "pulltram"),
                        Tuple.tuple("412-2-tram-trailer-1955", "pulltram"));
        assertThat(pairDao.findPair(tram, pulltram)).isPresent();
        assertThat(pairDao.findPair(tram, pulltrain)).isEmpty();

        // The same pair cannot be stored twice.
        assertThatThrownBy(() -> pairDao.insertPair(train410, pulltrain, "again"))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(pairDao.deletePair(first.getLegoWoodenToyBricklinkPairId())).isTrue();
        assertThat(pairDao.deletePair(first.getLegoWoodenToyBricklinkPairId())).isFalse();
        assertThat(pairDao.findPairs(train410)).extracting(LegoWoodenToyBricklinkPair::getBricklinkItemNumber)
                .containsExactly("pulltrain11");
    }

    @Test
    void theNumberRuleSuggestsAToyEarlyGearItemWithTheSameNumber() {
        int rooster = wooden("210-1-rooster-1937", "210/1", "Rooster", "1937");
        int gun = wooden("325-peace-gun-1945", "325", "Peace Gun", "1945");
        int duck = wooden("20-duck-1935", "20", "Duck", "1934/1936");
        bricklinkGear("210.1", "Wooden Rooster", 1937, toyEarly);
        bricklinkGear("325", "Wooden Gun", 1949, toyEarly);
        bricklinkGear("20", "Polybag of 20", 2001, otherCategory);
        bricklinkItem("B", "210.1", "Idea Book 210.1", 1937, toyEarly);

        // BrickLink writes 210.1 where LEGO writes 210/1. A book with the number is not a toy.
        assertThat(pairDao.findCandidates(rooster))
                .extracting(LegoWoodenToyBricklinkCandidate::getSource,
                        LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber,
                        LegoWoodenToyBricklinkCandidate::getBricklinkItemTypeCode,
                        LegoWoodenToyBricklinkCandidate::getYearAgrees)
                .containsExactly(Tuple.tuple("NUMBER_RULE", "210.1", "G", true));
        // A number that belongs to one entry is suggested even when the years differ, and says so.
        assertThat(pairDao.findCandidates(gun))
                .extracting(LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber,
                        LegoWoodenToyBricklinkCandidate::getYearAgrees)
                .containsExactly(Tuple.tuple("325", false));
        // An item outside "Toy, Early" is not a wooden toy.
        assertThat(pairDao.findCandidates(duck)).isEmpty();
        assertThat(pairDao.findCandidates(999_999)).isEmpty();
    }

    @Test
    void aSharedProductNumberIsSuggestedOnlyForTheEntryWhoseYearAgrees() {
        int ferry = wooden("330-ferry-1957", "330", "Ferry", "1957");
        int train = wooden("330-train-1943", "330", "Train", "1943");
        int van = wooden("401-van-1943", "401", "Delivery Van", "1943");
        int train401 = wooden("401-train-1955", "401", "Train", "1955");
        bricklinkGear("330", "Wooden Ferry", 1957, toyEarly);
        bricklinkGear("401", "Wooden Toy 401", null, toyEarly);

        assertThat(pairDao.findCandidates(ferry)).extracting(LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber)
                .containsExactly("330");
        // BrickLink 330 is the Ferry: it is never offered for the 330 train.
        assertThat(pairDao.findCandidates(train)).isEmpty();
        // With no year on BrickLink's side, nothing tells the two 401 entries apart.
        assertThat(pairDao.findCandidates(van)).isEmpty();
        assertThat(pairDao.findCandidates(train401)).isEmpty();
    }

    @Test
    void aConfirmedPairComesFirstAndWinsOverTheRule() {
        int train = wooden("330-train-1943", "330", "Train", "1943");
        int gun = wooden("325-peace-gun-1945", "325", "Peace Gun", "1945");
        int otherGun = wooden("326-gun-1946", "326", "Gun", "1946");
        int pulltrain6 = bricklinkGear("pulltrain6", "Wooden Pull-Along - Train", null, toyEarly);
        int bricklink325 = bricklinkGear("325", "Wooden Gun", 1945, toyEarly);
        int bricklink326 = bricklinkGear("326", "Wooden Gun", 1946, toyEarly);

        LegoWoodenToyBricklinkPair pair = pairDao.insertPair(train, pulltrain6, "the 330 train");
        pairDao.insertPair(gun, bricklink325, null);
        pairDao.insertPair(gun, bricklink326, "the owner says 326 is this gun");

        assertThat(pairDao.findCandidates(train))
                .extracting(LegoWoodenToyBricklinkCandidate::getSource,
                        LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber,
                        LegoWoodenToyBricklinkCandidate::getLegoWoodenToyBricklinkPairId,
                        LegoWoodenToyBricklinkCandidate::getNote)
                .containsExactly(Tuple.tuple("CONFIRMED", "pulltrain6", pair.getLegoWoodenToyBricklinkPairId(),
                        "the 330 train"));
        // The rule also finds 325 for the gun: the confirmed pair is not repeated as a suggestion.
        assertThat(pairDao.findCandidates(gun))
                .extracting(LegoWoodenToyBricklinkCandidate::getSource, LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber)
                .containsExactly(Tuple.tuple("CONFIRMED", "325"), Tuple.tuple("CONFIRMED", "326"));
        // The owner confirmed BrickLink 326 for another entry, so the rule does not offer it here.
        assertThat(pairDao.findCandidates(otherGun)).isEmpty();
    }

    @Test
    void anItemBricklinkNoLongerListsIsNotSuggestedAndAConfirmedPairSaysSo() {
        int ferry = wooden("330-ferry-1957", "330", "Ferry", "1957");
        int gone = bricklinkGear("ferry", "Wooden Ferry", 1957, toyEarly);
        int bricklink330 = bricklinkGear("330", "Wooden Ferry", 1957, toyEarly);
        pairDao.insertPair(ferry, gone, null);

        // A gear load that carried 330 and not the old key.
        externalCatalogItemDao.upsert(ExternalCatalogItem.builder().externalCatalogItemId(bricklink330)
                .externalServiceId(BRICKLINK).externalItemKey("330").itemName("Wooden Ferry").itemTypeCode("G")
                .yearReleased(1957).lastSeenAt(LOAD).build());
        externalCatalogItemDao.recordCatalogLoad(BRICKLINK, "G", LOAD);

        assertThat(pairDao.findCandidates(ferry))
                .extracting(LegoWoodenToyBricklinkCandidate::getSource,
                        LegoWoodenToyBricklinkCandidate::getBricklinkItemNumber,
                        LegoWoodenToyBricklinkCandidate::getNoLongerListed)
                .containsExactly(Tuple.tuple("CONFIRMED", "ferry", true), Tuple.tuple("NUMBER_RULE", "330", false));
        assertThat(pairDao.findPairs(ferry)).singleElement()
                .satisfies(pair -> assertThat(pair.getBricklinkNoLongerListed()).isTrue());

        // Once BrickLink drops 330 too, the rule has nothing to suggest.
        externalCatalogItemDao.recordCatalogLoad(BRICKLINK, "G", LOAD.plusDays(1));
        assertThat(pairDao.findCandidates(ferry)).extracting(LegoWoodenToyBricklinkCandidate::getSource)
                .containsExactly("CONFIRMED");
    }

    @Test
    void ownedWoodenToysComeWithEachBricklinkLinkOrWithNone() {
        int ferry = wooden("330-ferry-1957", "330", "Ferry", "1957");
        int train = wooden("330-train-1943", "330", "Train", "1943");
        int bricklink330 = bricklinkGear("330", "Wooden Ferry", 1957, toyEarly);
        int set = bricklinkItem("S", "7750-1", "Steam Engine", 1980, otherCategory);

        ItemInventory linked = itemInventoryDao.insert(ownedItem("uuid-ferry"));
        itemInventoryExternalCatalogItemDao.link(linked.getItemInventoryId(), ferry);
        itemInventoryExternalCatalogItemDao.link(linked.getItemInventoryId(), bricklink330);
        ItemInventory unlinked = itemInventoryDao.insert(ownedItem("uuid-train"));
        itemInventoryExternalCatalogItemDao.link(unlinked.getItemInventoryId(), train);
        ItemInventory brickSet = itemInventoryDao.insert(ownedItem("uuid-set"));
        itemInventoryExternalCatalogItemDao.link(brickSet.getItemInventoryId(), set);

        assertThat(pairDao.findOwnedWoodenToyLinks())
                .extracting(LegoWoodenToyOwnedBricklinkLink::getItemInventoryId,
                        LegoWoodenToyOwnedBricklinkLink::getWoodenToyKey,
                        LegoWoodenToyOwnedBricklinkLink::getBricklinkItemNumber,
                        LegoWoodenToyOwnedBricklinkLink::getBricklinkNoLongerListed)
                .containsExactly(Tuple.tuple(linked.getItemInventoryId(), "330-ferry-1957", "330", false),
                        Tuple.tuple(unlinked.getItemInventoryId(), "330-train-1943", null, null));

        externalCatalogItemDao.recordCatalogLoad(BRICKLINK, "G", LOAD);
        assertThat(pairDao.findOwnedWoodenToyLinks()).first()
                .satisfies(link -> assertThat(link.getBricklinkNoLongerListed()).isTrue());
    }

    @Test
    void launchYearsAreReadFromTheTextLegoWrote() {
        assertThat(LegoWoodenToyBricklinkPairDao.years("1957")).containsExactly(1957);
        assertThat(LegoWoodenToyBricklinkPairDao.years("1934/ 1936")).containsExactlyInAnyOrder(1934, 1936);
        assertThat(LegoWoodenToyBricklinkPairDao.years("1937 og  1940")).containsExactlyInAnyOrder(1937, 1940);
        assertThat(LegoWoodenToyBricklinkPairDao.years("1930'erne (primo)")).containsExactly(1930);
        assertThat(LegoWoodenToyBricklinkPairDao.years("N/A")).isEmpty();
        assertThat(LegoWoodenToyBricklinkPairDao.years(null)).isEmpty();
    }

    private int wooden(String slug, String productNumber, String englishTitle, String launchYear) {
        ExternalCatalogItem entry = externalCatalogItemDao.insert(ExternalCatalogItem.builder()
                .externalServiceId(LEGO)
                .externalItemKey(slug)
                .externalUniqueKey("blt-" + slug)
                .itemName(englishTitle)
                .itemTypeCode(LegoWoodenToyCatalogItem.ITEM_TYPE_CODE)
                .build());
        legoWoodenToyCatalogDao.upsertItem(LegoWoodenToyCatalogItem.builder()
                .externalCatalogItemId(entry.getExternalCatalogItemId())
                .entrySource(LegoWoodenToyCatalogItem.SOURCE_LEGO_COM)
                .productNumber(productNumber)
                .englishTitle(englishTitle)
                .launchYearText(launchYear)
                .build());
        return entry.getExternalCatalogItemId();
    }

    private int bricklinkGear(String number, String name, Integer year, ExternalCategory category) {
        return bricklinkItem("G", number, name, year, category);
    }

    private int bricklinkItem(String itemType, String number, String name, Integer year, ExternalCategory category) {
        ExternalCatalogItem item = externalCatalogItemDao.insert(ExternalCatalogItem.builder()
                .externalServiceId(BRICKLINK)
                .externalItemKey(number)
                .itemName(name)
                .itemTypeCode(itemType)
                .yearReleased(year)
                .build());
        externalCatalogItemCategoryDao.upsert(ExternalCatalogItemCategory.builder()
                .externalCatalogItemId(item.getExternalCatalogItemId())
                .externalCategoryId(category.getExternalCategoryId())
                .primary(true)
                .build());
        return item.getExternalCatalogItemId();
    }

    private static ItemInventory ownedItem(String uuid) {
        ItemInventory item = new ItemInventory();
        item.setUuid(uuid);
        item.setBoxNumber(1);
        item.setDescription("Inventory " + uuid);
        item.setActive(true);
        item.setForSale(false);
        item.setNewOrUsed("USED");
        item.setCompleteness("COMPLETE");
        item.setItemConditionId(1);
        item.setBoxConditionId(1);
        item.setInstructionsConditionId(1);
        item.setSealed(false);
        item.setBuiltOnce(true);
        return item;
    }
}
