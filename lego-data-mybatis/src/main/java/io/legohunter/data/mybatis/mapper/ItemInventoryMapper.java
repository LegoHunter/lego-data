package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.ItemInventorySearchCriteria;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.Set;

public interface ItemInventoryMapper {
    String ALL_COLUMNS = """
            ii.item_inventory_id,
            ii.uuid,
            ii.box_number,
            ii.box_index,
            ii.purchase_price,
            ii.price_status_code,
            ii.description,
            ii.internal_notes,
            ii.active,
            ii.for_sale,
            ii.new_or_used,
            ii.completeness,
            ii.item_condition_id,
            ii.box_condition_id,
            ii.instructions_condition_id,
            ii.sealed,
            ii.built_once,
            ii.inventory_state_code,
            ii.inventory_state_changed_at,
            ii.sale_intent_code,
            ii.sale_intent_updated_at,
            ii.sale_intent_note,
            iieci.item_inventory_id AS iieci_item_inventory_id,
            iieci.external_catalog_item_id AS iieci_external_catalog_item_id,
            iieci.is_primary AS iieci_is_primary,
            iieci.created_at AS iieci_created_at,
            eci.external_catalog_item_id AS iieci_eci_external_catalog_item_id,
            eci.external_service_id AS iieci_eci_external_service_id,
            eci.external_item_key AS iieci_eci_external_item_key,
            eci.external_unique_key AS iieci_eci_external_unique_key,
            eci.item_name AS iieci_eci_item_name,
            eci.item_type_code AS iieci_eci_item_type_code,
            eci.item_url AS iieci_eci_item_url,
            eci.year_released AS iieci_eci_year_released,
            eci.last_seen_at AS iieci_eci_last_seen_at,
            CASE WHEN eci.external_catalog_item_id IS NULL THEN NULL ELSE EXISTS (SELECT 1 FROM external_catalog_load ecl WHERE ecl.external_service_id = eci.external_service_id AND ecl.item_type_code = eci.item_type_code AND (eci.last_seen_at IS NULL OR ecl.last_loaded_at > eci.last_seen_at)) END AS iieci_eci_no_longer_listed,
            es.external_service_id AS iieci_eci_es_external_service_id,
            es.service_code AS iieci_eci_es_service_code,
            es.display_name AS iieci_eci_es_display_name,
            es.service_url AS iieci_eci_es_service_url,
            es.external_service_type_id AS iieci_eci_es_external_service_type_id,
            est.external_service_type_id AS iieci_eci_es_est_external_service_type_id,
            est.external_service_type_name AS iieci_eci_es_est_external_service_type_name,
            est.external_service_type_description AS iieci_eci_es_est_external_service_type_description
            """;

    String FROM_CLAUSE = """
            FROM item_inventory ii
            LEFT JOIN item_inventory_external_catalog_item iieci
                ON iieci.item_inventory_id = ii.item_inventory_id
            LEFT JOIN external_catalog_item eci
                ON eci.external_catalog_item_id = iieci.external_catalog_item_id
            LEFT JOIN external_service es
                ON es.external_service_id = eci.external_service_id
            LEFT JOIN external_service_type est
                ON est.external_service_type_id = es.external_service_type_id
            """;

    /**
     * The search filters, written against {@code item_inventory ii} alone. The catalog filters are an
     * EXISTS on the item's links, so an item with several links is still one row, and a match on any
     * one link selects the item with all of them.
     *
     * <p>{@code itemNumber} matches a catalog item's key, or the Product Number of a LEGO wooden toys
     * catalog entry, whose key is its address slug. {@code catalogServiceCode} limits the match to one
     * catalog; on its own it selects items that have a link in that catalog.
     */
    String SEARCH_WHERE_CLAUSE = """
            <where>
                <if test="(criteria.itemNumber != null and criteria.itemNumber != '') or (criteria.catalogServiceCode != null and criteria.catalogServiceCode != '')">
                    AND EXISTS (
                        SELECT 1
                        FROM item_inventory_external_catalog_item fl
                        JOIN external_catalog_item fe
                            ON fe.external_catalog_item_id = fl.external_catalog_item_id
                        <if test="criteria.catalogServiceCode != null and criteria.catalogServiceCode != ''">
                        JOIN external_service fs
                            ON fs.external_service_id = fe.external_service_id
                            AND fs.service_code = #{criteria.catalogServiceCode}
                        </if>
                        WHERE fl.item_inventory_id = ii.item_inventory_id
                        <if test="criteria.itemNumber != null and criteria.itemNumber != ''">
                        AND (
                            fe.external_item_key = #{criteria.itemNumber}
                            OR EXISTS (
                                SELECT 1
                                FROM lego_wooden_toy_catalog_item fw
                                WHERE fw.external_catalog_item_id = fe.external_catalog_item_id
                                AND fw.product_number = #{criteria.itemNumber}
                            )
                        )
                        </if>
                    )
                </if>
                <if test="criteria.description != null and criteria.description != ''">
                    AND LOWER(ii.description) LIKE LOWER(CONCAT('%', #{criteria.description}, '%'))
                </if>
                <if test="criteria.boxNumber != null">
                    AND ii.box_number = #{criteria.boxNumber}
                </if>
                <if test="criteria.inventoryStateCode != null and criteria.inventoryStateCode != ''">
                    AND ii.inventory_state_code = #{criteria.inventoryStateCode}
                </if>
                <if test="criteria.saleIntentCode != null and criteria.saleIntentCode != ''">
                    AND ii.sale_intent_code = #{criteria.saleIntentCode}
                </if>
                <if test="criteria.active != null">
                    AND ii.active = #{criteria.active}
                </if>
                <if test="criteria.newOrUsed != null and criteria.newOrUsed != ''">
                    AND ii.new_or_used = #{criteria.newOrUsed}
                </if>
                <if test="criteria.completeness != null and criteria.completeness != ''">
                    AND ii.completeness = #{criteria.completeness}
                </if>
                <if test="criteria.itemConditionCode != null and criteria.itemConditionCode != ''">
                    AND ii.item_condition_id IN (SELECT condition_id FROM `condition` WHERE condition_code = #{criteria.itemConditionCode})
                </if>
                <if test="criteria.boxConditionCode != null and criteria.boxConditionCode != ''">
                    AND ii.box_condition_id IN (SELECT condition_id FROM `condition` WHERE condition_code = #{criteria.boxConditionCode})
                </if>
                <if test="criteria.instructionsConditionCode != null and criteria.instructionsConditionCode != ''">
                    AND ii.instructions_condition_id IN (SELECT condition_id FROM `condition` WHERE condition_code = #{criteria.instructionsConditionCode})
                </if>
                <if test="criteria.transactionDateFrom != null">
                    AND EXISTS (
                        SELECT 1
                        FROM transaction_item ti
                        JOIN transactions t ON t.transaction_id = ti.transaction_id
                        WHERE ti.item_inventory_id = ii.item_inventory_id
                        AND t.transaction_date &gt;= #{criteria.transactionDateFrom,jdbcType=DATE}
                    )
                </if>
                <if test="criteria.transactionDateTo != null">
                    AND EXISTS (
                        SELECT 1
                        FROM transaction_item ti
                        JOIN transactions t ON t.transaction_id = ti.transaction_id
                        WHERE ti.item_inventory_id = ii.item_inventory_id
                        AND t.transaction_date &lt;= #{criteria.transactionDateTo,jdbcType=DATE}
                    )
                </if>
            </where>
            """;

    @Select("SELECT " + ALL_COLUMNS + " " + FROM_CLAUSE)
    @ResultMap("itemInventoryResultMap")
    Set<ItemInventory> findAll();

    /**
     * One page of items, each with all of its catalog links. The limit and offset count items: they are
     * applied to the item ids first, and the links are joined to that page. Applied to the joined rows
     * instead, an item with two links would take two places and pages would come up short.
     */
    @Select("""
            <script>
            SELECT ${columns}
            ${fromClause}
            JOIN (
                SELECT ii.item_inventory_id
                FROM item_inventory ii
            """ + SEARCH_WHERE_CLAUSE + """
                ORDER BY ii.item_inventory_id
                LIMIT #{criteria.limit} OFFSET #{criteria.offset}
            ) page
                ON page.item_inventory_id = ii.item_inventory_id
            ORDER BY ii.item_inventory_id
            </script>
            """)
    @ResultMap("itemInventoryResultMap")
    Set<ItemInventory> search(
            @Param("criteria") ItemInventorySearchCriteria criteria,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default Set<ItemInventory> search(ItemInventorySearchCriteria criteria) {
        return search(criteria, ALL_COLUMNS, FROM_CLAUSE);
    }

    /** The number of items the same criteria select, whatever the page. */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM item_inventory ii
            """ + SEARCH_WHERE_CLAUSE + """
            </script>
            """)
    int countSearch(@Param("criteria") ItemInventorySearchCriteria criteria);

    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE ii.item_inventory_id = #{itemInventoryId}
            """)
    @ResultMap("itemInventoryResultMap")
    Optional<ItemInventory> findByItemInventoryId(
            @Param("itemInventoryId") Integer itemInventoryId,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    /**
     * Locks the item's row until the caller's transaction ends, so work that reads several of the item's rows
     * and then writes (for example the photo keyword rules, HOMELAB-96) cannot interleave with another worker.
     * Returns the id, or null when there is no such item.
     */
    @Select("SELECT item_inventory_id FROM item_inventory WHERE item_inventory_id = #{itemInventoryId} FOR UPDATE")
    Integer lockByItemInventoryId(Integer itemInventoryId);

    default Optional<ItemInventory> findByItemInventoryId(Integer itemInventoryId) {
        return findByItemInventoryId(itemInventoryId, ALL_COLUMNS, FROM_CLAUSE);
    }

    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE ii.uuid = #{uuid}
            """)
    @ResultMap("itemInventoryResultMap")
    Optional<ItemInventory> findByUuid(
            @Param("uuid") String uuid,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default Optional<ItemInventory> findByUuid(String uuid) {
        return findByUuid(uuid, ALL_COLUMNS, FROM_CLAUSE);
    }

    @Insert("""
            INSERT INTO item_inventory (
                uuid,
                box_number,
                box_index,
                purchase_price,
                price_status_code,
                description,
                internal_notes,
                active,
                for_sale,
                new_or_used,
                completeness,
                item_condition_id,
                box_condition_id,
                instructions_condition_id,
                sealed,
                built_once,
                inventory_state_code,
                inventory_state_changed_at,
                sale_intent_code,
                sale_intent_updated_at,
                sale_intent_note
            )
            VALUES (
                #{uuid},
                #{boxNumber},
                #{boxIndex},
                #{purchasePrice},
                COALESCE(#{priceStatusCode}, 'UNKNOWN'),
                #{description},
                #{internalNotes},
                #{active},
                #{forSale},
                #{newOrUsed},
                #{completeness},
                #{itemConditionId},
                #{boxConditionId},
                #{instructionsConditionId},
                #{sealed},
                #{builtOnce},
                COALESCE(#{inventoryStateCode}, 'AVAILABLE'),
                COALESCE(#{inventoryStateChangedAt}, CURRENT_TIMESTAMP),
                COALESCE(#{saleIntentCode}, 'UNDECIDED'),
                COALESCE(#{saleIntentUpdatedAt}, CURRENT_TIMESTAMP),
                #{saleIntentNote}
            )
            """)
    @Options(useGeneratedKeys = true, keyColumn = "item_inventory_id", keyProperty = "itemInventoryId")
    int insert(ItemInventory itemInventory);

    @Update("""
            UPDATE item_inventory
            SET uuid = #{uuid},
                box_number = #{boxNumber},
                box_index = #{boxIndex},
                purchase_price = #{purchasePrice},
                price_status_code = COALESCE(#{priceStatusCode}, price_status_code, 'UNKNOWN'),
                description = #{description},
                internal_notes = #{internalNotes},
                active = #{active},
                for_sale = #{forSale},
                new_or_used = #{newOrUsed},
                completeness = #{completeness},
                item_condition_id = #{itemConditionId},
                box_condition_id = #{boxConditionId},
                instructions_condition_id = #{instructionsConditionId},
                sealed = #{sealed},
                built_once = #{builtOnce},
                inventory_state_code = COALESCE(#{inventoryStateCode}, inventory_state_code, 'AVAILABLE'),
                inventory_state_changed_at = COALESCE(#{inventoryStateChangedAt}, inventory_state_changed_at, CURRENT_TIMESTAMP),
                sale_intent_code = COALESCE(#{saleIntentCode}, sale_intent_code, 'UNDECIDED'),
                sale_intent_updated_at = COALESCE(#{saleIntentUpdatedAt}, sale_intent_updated_at, CURRENT_TIMESTAMP),
                sale_intent_note = #{saleIntentNote}
            WHERE item_inventory_id = #{itemInventoryId}
            """)
    int update(ItemInventory itemInventory);

    @Update("""
            UPDATE item_inventory
            SET inventory_state_code = #{inventoryStateCode},
                inventory_state_changed_at = COALESCE(#{inventoryStateChangedAt}, CURRENT_TIMESTAMP)
            WHERE item_inventory_id = #{itemInventoryId}
            """)
    int updateInventoryState(
            @Param("itemInventoryId") Integer itemInventoryId,
            @Param("inventoryStateCode") String inventoryStateCode,
            @Param("inventoryStateChangedAt") ZonedDateTime inventoryStateChangedAt
    );

    @Update("""
            UPDATE item_inventory
            SET sale_intent_code = #{saleIntentCode},
                sale_intent_updated_at = COALESCE(#{saleIntentUpdatedAt}, CURRENT_TIMESTAMP),
                sale_intent_note = #{saleIntentNote}
            WHERE item_inventory_id = #{itemInventoryId}
            """)
    int updateSaleIntent(
            @Param("itemInventoryId") Integer itemInventoryId,
            @Param("saleIntentCode") String saleIntentCode,
            @Param("saleIntentUpdatedAt") ZonedDateTime saleIntentUpdatedAt,
            @Param("saleIntentNote") String saleIntentNote
    );

    @Delete("DELETE FROM item_inventory WHERE item_inventory_id = #{itemInventoryId}")
    int delete(Integer itemInventoryId);

    @Insert("""
            INSERT INTO item_inventory (
                item_inventory_id,
                uuid,
                box_number,
                box_index,
                purchase_price,
                price_status_code,
                description,
                internal_notes,
                active,
                for_sale,
                new_or_used,
                completeness,
                item_condition_id,
                box_condition_id,
                instructions_condition_id,
                sealed,
                built_once,
                inventory_state_code,
                inventory_state_changed_at,
                sale_intent_code,
                sale_intent_updated_at,
                sale_intent_note
            )
            VALUES (
                #{itemInventoryId},
                #{uuid},
                #{boxNumber},
                #{boxIndex},
                #{purchasePrice},
                COALESCE(#{priceStatusCode}, 'UNKNOWN'),
                #{description},
                #{internalNotes},
                #{active},
                #{forSale},
                #{newOrUsed},
                #{completeness},
                #{itemConditionId},
                #{boxConditionId},
                #{instructionsConditionId},
                #{sealed},
                #{builtOnce},
                COALESCE(#{inventoryStateCode}, 'AVAILABLE'),
                COALESCE(#{inventoryStateChangedAt}, CURRENT_TIMESTAMP),
                COALESCE(#{saleIntentCode}, 'UNDECIDED'),
                COALESCE(#{saleIntentUpdatedAt}, CURRENT_TIMESTAMP),
                #{saleIntentNote}
            )
            ON DUPLICATE KEY UPDATE
                uuid = VALUES(uuid),
                box_number = VALUES(box_number),
                box_index = VALUES(box_index),
                purchase_price = VALUES(purchase_price),
                price_status_code = COALESCE(#{priceStatusCode}, price_status_code),
                description = VALUES(description),
                internal_notes = VALUES(internal_notes),
                active = VALUES(active),
                for_sale = VALUES(for_sale),
                new_or_used = VALUES(new_or_used),
                completeness = VALUES(completeness),
                item_condition_id = VALUES(item_condition_id),
                box_condition_id = VALUES(box_condition_id),
                instructions_condition_id = VALUES(instructions_condition_id),
                sealed = VALUES(sealed),
                built_once = VALUES(built_once),
                inventory_state_code = COALESCE(VALUES(inventory_state_code), inventory_state_code, 'AVAILABLE'),
                inventory_state_changed_at = COALESCE(VALUES(inventory_state_changed_at), inventory_state_changed_at, CURRENT_TIMESTAMP),
                sale_intent_code = COALESCE(VALUES(sale_intent_code), sale_intent_code, 'UNDECIDED'),
                sale_intent_updated_at = COALESCE(VALUES(sale_intent_updated_at), sale_intent_updated_at, CURRENT_TIMESTAMP),
                sale_intent_note = VALUES(sale_intent_note)
            """)
    @Options(useGeneratedKeys = true, keyColumn = "item_inventory_id", keyProperty = "itemInventoryId")
    int upsert(ItemInventory itemInventory);
}
