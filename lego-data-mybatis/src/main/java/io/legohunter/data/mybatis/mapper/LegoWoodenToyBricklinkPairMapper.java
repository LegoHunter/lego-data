package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.LegoWoodenToyBricklinkPair;
import io.legohunter.data.dto.LegoWoodenToyOwnedBricklinkLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Optional;

/**
 * Owner-confirmed pairs of a wooden toys catalog entry and a BrickLink catalog item, and the queries that
 * the number rule and the notice after a catalog load are built on.
 */
public interface LegoWoodenToyBricklinkPairMapper {
    /** True when a catalog load of the item's service and item type is recorded and did not carry the item. */
    String BRICKLINK_NO_LONGER_LISTED = """
            EXISTS (SELECT 1
                    FROM external_catalog_load ecl
                    WHERE ecl.external_service_id = b.external_service_id
                      AND ecl.item_type_code = b.item_type_code
                      AND (b.last_seen_at IS NULL OR ecl.last_loaded_at > b.last_seen_at))
            """;

    String PAIR_SELECT = """
            SELECT p.lego_wooden_toy_bricklink_pair_id,
                   p.wooden_toy_catalog_item_id,
                   p.bricklink_catalog_item_id,
                   p.note,
                   p.confirmed_at,
                   we.external_item_key AS wooden_toy_key,
                   w.product_number AS wooden_toy_product_number,
                   w.english_title AS wooden_toy_english_title,
                   w.launch_year_text AS wooden_toy_launch_year_text,
                   b.external_item_key AS bricklink_item_number,
                   b.item_type_code AS bricklink_item_type_code,
                   b.item_name AS bricklink_item_name,
                   b.item_url AS bricklink_item_url,
                   b.year_released AS bricklink_year_released,
            """ + BRICKLINK_NO_LONGER_LISTED + """
                   AS bricklink_no_longer_listed
            FROM lego_wooden_toy_bricklink_pair p
                     JOIN lego_wooden_toy_catalog_item w ON w.external_catalog_item_id = p.wooden_toy_catalog_item_id
                     JOIN external_catalog_item we ON we.external_catalog_item_id = p.wooden_toy_catalog_item_id
                     JOIN external_catalog_item b ON b.external_catalog_item_id = p.bricklink_catalog_item_id
            """;

    @Insert("""
            INSERT INTO lego_wooden_toy_bricklink_pair (wooden_toy_catalog_item_id, bricklink_catalog_item_id, note)
            VALUES (#{woodenToyCatalogItemId}, #{bricklinkCatalogItemId}, #{note})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "legoWoodenToyBricklinkPairId",
            keyColumn = "lego_wooden_toy_bricklink_pair_id")
    int insertPair(LegoWoodenToyBricklinkPair pair);

    @Delete("DELETE FROM lego_wooden_toy_bricklink_pair WHERE lego_wooden_toy_bricklink_pair_id = #{pairId}")
    int deletePair(@Param("pairId") Integer pairId);

    @Select(PAIR_SELECT + "WHERE p.lego_wooden_toy_bricklink_pair_id = #{pairId}")
    @Results(id = "legoWoodenToyBricklinkPairResultMap", value = {
            @Result(property = "legoWoodenToyBricklinkPairId", column = "lego_wooden_toy_bricklink_pair_id", id = true),
            @Result(property = "woodenToyCatalogItemId", column = "wooden_toy_catalog_item_id"),
            @Result(property = "bricklinkCatalogItemId", column = "bricklink_catalog_item_id"),
            @Result(property = "note", column = "note"),
            @Result(property = "confirmedAt", column = "confirmed_at"),
            @Result(property = "woodenToyKey", column = "wooden_toy_key"),
            @Result(property = "woodenToyProductNumber", column = "wooden_toy_product_number"),
            @Result(property = "woodenToyEnglishTitle", column = "wooden_toy_english_title"),
            @Result(property = "woodenToyLaunchYearText", column = "wooden_toy_launch_year_text"),
            @Result(property = "bricklinkItemNumber", column = "bricklink_item_number"),
            @Result(property = "bricklinkItemTypeCode", column = "bricklink_item_type_code"),
            @Result(property = "bricklinkItemName", column = "bricklink_item_name"),
            @Result(property = "bricklinkItemUrl", column = "bricklink_item_url"),
            @Result(property = "bricklinkYearReleased", column = "bricklink_year_released"),
            @Result(property = "bricklinkNoLongerListed", column = "bricklink_no_longer_listed")
    })
    Optional<LegoWoodenToyBricklinkPair> findPair(@Param("pairId") Integer pairId);

    @Select(PAIR_SELECT + """
            WHERE p.wooden_toy_catalog_item_id = #{woodenToyCatalogItemId}
              AND p.bricklink_catalog_item_id = #{bricklinkCatalogItemId}
            """)
    @ResultMap("legoWoodenToyBricklinkPairResultMap")
    Optional<LegoWoodenToyBricklinkPair> findPairByItems(
            @Param("woodenToyCatalogItemId") Integer woodenToyCatalogItemId,
            @Param("bricklinkCatalogItemId") Integer bricklinkCatalogItemId);

    /** The pairs of one wooden toys entry, in the order they were confirmed. */
    @Select(PAIR_SELECT + """
            WHERE p.wooden_toy_catalog_item_id = #{woodenToyCatalogItemId}
            ORDER BY p.confirmed_at, p.lego_wooden_toy_bricklink_pair_id
            """)
    @ResultMap("legoWoodenToyBricklinkPairResultMap")
    List<LegoWoodenToyBricklinkPair> findPairsByWoodenToy(@Param("woodenToyCatalogItemId") Integer woodenToyCatalogItemId);

    /** Every pair, ordered by the wooden entry's Product Number and key. */
    @Select(PAIR_SELECT + "ORDER BY w.product_number_sortable, we.external_item_key, p.lego_wooden_toy_bricklink_pair_id")
    @ResultMap("legoWoodenToyBricklinkPairResultMap")
    List<LegoWoodenToyBricklinkPair> findAllPairs();

    /** How many wooden entries other than this one the owner has confirmed the BrickLink item for. */
    @Select("""
            SELECT COUNT(*)
            FROM lego_wooden_toy_bricklink_pair
            WHERE bricklink_catalog_item_id = #{bricklinkCatalogItemId}
              AND wooden_toy_catalog_item_id <> #{woodenToyCatalogItemId}
            """)
    int countPairsWithOtherWoodenToys(@Param("bricklinkCatalogItemId") Integer bricklinkCatalogItemId,
                                      @Param("woodenToyCatalogItemId") Integer woodenToyCatalogItemId);

    /**
     * The BrickLink items the number rule can suggest for a Product Number: items of one item type in one
     * BrickLink category that BrickLink still lists, whose number equals the Product Number once BrickLink's
     * {@code .} is read as LEGO's {@code /} ({@code 210.1} is {@code 210/1}), ignoring case.
     */
    @Select("""
            SELECT b.external_catalog_item_id,
                   b.external_service_id,
                   b.external_item_key,
                   b.item_name,
                   b.item_type_code,
                   b.item_url,
                   b.year_released
            FROM external_catalog_item b
            WHERE b.external_service_id = #{externalServiceId}
              AND b.item_type_code = #{itemTypeCode}
              AND LOWER(REPLACE(b.external_item_key, '.', '/')) = LOWER(#{productNumber})
              AND EXISTS (SELECT 1
                          FROM external_catalog_item_category ecic
                                   JOIN external_category ec ON ec.external_category_id = ecic.external_category_id
                          WHERE ecic.external_catalog_item_id = b.external_catalog_item_id
                            AND ec.external_service_id = b.external_service_id
                            AND ec.external_category_key = #{externalCategoryKey})
              AND NOT
            """ + BRICKLINK_NO_LONGER_LISTED + """
            ORDER BY b.external_item_key
            """)
    @Results(id = "numberRuleMatchResultMap", value = {
            @Result(property = "externalCatalogItemId", column = "external_catalog_item_id", id = true),
            @Result(property = "externalServiceId", column = "external_service_id"),
            @Result(property = "externalItemKey", column = "external_item_key"),
            @Result(property = "itemName", column = "item_name"),
            @Result(property = "itemTypeCode", column = "item_type_code"),
            @Result(property = "itemUrl", column = "item_url"),
            @Result(property = "yearReleased", column = "year_released")
    })
    List<ExternalCatalogItem> findNumberRuleMatches(@Param("externalServiceId") Integer externalServiceId,
                                                    @Param("itemTypeCode") String itemTypeCode,
                                                    @Param("externalCategoryKey") String externalCategoryKey,
                                                    @Param("productNumber") String productNumber);

    /**
     * Every owned wooden toy in one inventory state, with each of its catalog links of one other service,
     * or one row with nulls when it has none. An owned wooden toy is an item linked to a wooden toys entry.
     */
    @Select("""
            SELECT ii.item_inventory_id,
                   wl.external_catalog_item_id AS wooden_toy_catalog_item_id,
                   we.external_item_key AS wooden_toy_key,
                   b.external_catalog_item_id AS bricklink_catalog_item_id,
                   b.external_item_key AS bricklink_item_number,
                   CASE WHEN b.external_catalog_item_id IS NULL THEN NULL ELSE
            """ + BRICKLINK_NO_LONGER_LISTED + """
                   END AS bricklink_no_longer_listed
            FROM item_inventory ii
                     JOIN item_inventory_external_catalog_item wl ON wl.item_inventory_id = ii.item_inventory_id
                     JOIN lego_wooden_toy_catalog_item w ON w.external_catalog_item_id = wl.external_catalog_item_id
                     JOIN external_catalog_item we ON we.external_catalog_item_id = wl.external_catalog_item_id
                     LEFT JOIN (item_inventory_external_catalog_item bl
                         JOIN external_catalog_item b ON b.external_catalog_item_id = bl.external_catalog_item_id
                                                      AND b.external_service_id = #{externalServiceId})
                               ON bl.item_inventory_id = ii.item_inventory_id
            WHERE ii.inventory_state_code = #{inventoryStateCode}
            ORDER BY ii.item_inventory_id, b.external_item_key
            """)
    @Results(id = "legoWoodenToyOwnedBricklinkLinkResultMap", value = {
            @Result(property = "itemInventoryId", column = "item_inventory_id"),
            @Result(property = "woodenToyCatalogItemId", column = "wooden_toy_catalog_item_id"),
            @Result(property = "woodenToyKey", column = "wooden_toy_key"),
            @Result(property = "bricklinkCatalogItemId", column = "bricklink_catalog_item_id"),
            @Result(property = "bricklinkItemNumber", column = "bricklink_item_number"),
            @Result(property = "bricklinkNoLongerListed", column = "bricklink_no_longer_listed")
    })
    List<LegoWoodenToyOwnedBricklinkLink> findOwnedWoodenToyLinks(@Param("externalServiceId") Integer externalServiceId,
                                                                  @Param("inventoryStateCode") String inventoryStateCode);
}
