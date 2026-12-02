package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ExternalCatalogItem;
import org.apache.ibatis.annotations.*;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ExternalCatalogItemMapper {
    String ALL_COLUMNS = """
            eci.external_catalog_item_id,
            eci.external_service_id,
            eci.external_item_key,
            eci.external_unique_key,
            eci.item_name,
            eci.item_type_code,
            eci.item_url,
            eci.year_released,
            eci.last_seen_at AS last_seen_at,
            CASE WHEN eci.external_catalog_item_id IS NULL THEN NULL ELSE EXISTS (SELECT 1 FROM external_catalog_load ecl WHERE ecl.external_service_id = eci.external_service_id AND ecl.item_type_code = eci.item_type_code AND (eci.last_seen_at IS NULL OR ecl.last_loaded_at > eci.last_seen_at)) END AS no_longer_listed,
            es.external_service_id AS es_external_service_id,
            es.service_code AS es_service_code,
            es.display_name AS es_display_name,
            es.service_url AS es_service_url,
            es.external_service_type_id AS es_external_service_type_id,
            est.external_service_type_id AS es_est_external_service_type_id,
            est.external_service_type_name AS es_est_external_service_type_name,
            est.external_service_type_description AS es_est_external_service_type_description
            """;

    String FROM_CLAUSE = """
            FROM external_catalog_item eci
            JOIN external_service es
                ON es.external_service_id = eci.external_service_id
            JOIN external_service_type est
                ON est.external_service_type_id = es.external_service_type_id
            """;

    @Select("""
            SELECT ${columns}
            ${fromClause}
            """)
    @ResultMap("externalCatalogItemResultMap")
    Set<ExternalCatalogItem> findAll(@Param("columns") String columns, @Param("fromClause") String fromClause);

    default Set<ExternalCatalogItem> findAll() {
        return findAll(ALL_COLUMNS, FROM_CLAUSE);
    }

    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE eci.external_catalog_item_id = #{externalCatalogItemId}
            """)
    @ResultMap("externalCatalogItemResultMap")
    Optional<ExternalCatalogItem> findByExternalCatalogItemId(
            @Param("externalCatalogItemId") Integer externalCatalogItemId,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default Optional<ExternalCatalogItem> findByExternalCatalogItemId(Integer externalCatalogItemId) {
        return findByExternalCatalogItemId(externalCatalogItemId, ALL_COLUMNS, FROM_CLAUSE);
    }

    /**
     * Every item of a service with this key, one per item type that uses it. A catalog item is identified by
     * service, item type and key: BrickLink numbers a set and a gear item independently, so one number can
     * name both.
     */
    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE eci.external_service_id = #{externalServiceId}
              AND eci.external_item_key = #{externalItemKey}
            ORDER BY eci.item_type_code
            """)
    @ResultMap("externalCatalogItemResultMap")
    List<ExternalCatalogItem> findAllByExternalServiceIdAndExternalItemKey(
            @Param("externalServiceId") Integer externalServiceId,
            @Param("externalItemKey") String externalItemKey,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default List<ExternalCatalogItem> findAllByExternalServiceIdAndExternalItemKey(Integer externalServiceId, String externalItemKey) {
        return findAllByExternalServiceIdAndExternalItemKey(externalServiceId, externalItemKey, ALL_COLUMNS, FROM_CLAUSE);
    }

    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE eci.external_service_id = #{externalServiceId}
              AND eci.item_type_code = #{itemTypeCode}
              AND eci.external_item_key = #{externalItemKey}
            """)
    @ResultMap("externalCatalogItemResultMap")
    Optional<ExternalCatalogItem> findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
            @Param("externalServiceId") Integer externalServiceId,
            @Param("itemTypeCode") String itemTypeCode,
            @Param("externalItemKey") String externalItemKey,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default Optional<ExternalCatalogItem> findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
            Integer externalServiceId, String itemTypeCode, String externalItemKey) {
        return findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
                externalServiceId, itemTypeCode, externalItemKey, ALL_COLUMNS, FROM_CLAUSE);
    }

    @Select("""
            SELECT ${columns}
            ${fromClause}
            WHERE eci.external_service_id = #{externalServiceId}
              AND eci.external_unique_key = #{externalUniqueKey}
            """)
    @ResultMap("externalCatalogItemResultMap")
    Optional<ExternalCatalogItem> findByExternalServiceIdAndExternalUniqueKey(
            @Param("externalServiceId") Integer externalServiceId,
            @Param("externalUniqueKey") String externalUniqueKey,
            @Param("columns") String columns,
            @Param("fromClause") String fromClause
    );

    default Optional<ExternalCatalogItem> findByExternalServiceIdAndExternalUniqueKey(Integer externalServiceId, String externalUniqueKey) {
        return findByExternalServiceIdAndExternalUniqueKey(externalServiceId, externalUniqueKey, ALL_COLUMNS, FROM_CLAUSE);
    }

    @Insert("""
            INSERT INTO external_catalog_item (external_service_id,
                                               external_item_key,
                                               external_unique_key,
                                               item_name,
                                               item_type_code,
                                               item_url,
                                               year_released,
                                               last_seen_at)
            VALUES (#{externalServiceId},
                    #{externalItemKey},
                    #{externalUniqueKey},
                    #{itemName},
                    #{itemTypeCode},
                    #{itemUrl},
                    #{yearReleased},
                    #{lastSeenAt})
            """)
    @Options(useGeneratedKeys = true, keyColumn = "external_catalog_item_id", keyProperty = "externalCatalogItemId")
    int insert(ExternalCatalogItem externalCatalogItem);

    @Update("""
            UPDATE external_catalog_item
            SET external_service_id = #{externalServiceId},
                external_item_key = #{externalItemKey},
                external_unique_key = #{externalUniqueKey},
                item_name = #{itemName},
                item_type_code = #{itemTypeCode},
                item_url = #{itemUrl},
                year_released = #{yearReleased}
            WHERE external_catalog_item_id = #{externalCatalogItemId}
            """)
    int update(ExternalCatalogItem externalCatalogItem);

    @Delete("DELETE FROM external_catalog_item WHERE external_catalog_item_id = #{externalCatalogItemId}")
    int delete(Integer externalCatalogItemId);

    @Insert("""
            INSERT INTO external_catalog_item (external_catalog_item_id,
                                               external_service_id,
                                               external_item_key,
                                               external_unique_key,
                                               item_name,
                                               item_type_code,
                                               item_url,
                                               year_released,
                                               last_seen_at)
            VALUES (#{externalCatalogItemId},
                    #{externalServiceId},
                    #{externalItemKey},
                    #{externalUniqueKey},
                    #{itemName},
                    #{itemTypeCode},
                    #{itemUrl},
                    #{yearReleased},
                    #{lastSeenAt})
            ON DUPLICATE KEY UPDATE
                external_service_id = VALUES(external_service_id),
                external_item_key = VALUES(external_item_key),
                external_unique_key = VALUES(external_unique_key),
                item_name = VALUES(item_name),
                item_type_code = VALUES(item_type_code),
                item_url = VALUES(item_url),
                year_released = VALUES(year_released),
                last_seen_at = COALESCE(VALUES(last_seen_at), last_seen_at)
            """)
    @Options(useGeneratedKeys = true, keyColumn = "external_catalog_item_id", keyProperty = "externalCatalogItemId")
    int upsert(ExternalCatalogItem externalCatalogItem);

    /**
     * Records that a catalog load of a service and item type was read to its end. Rows the load carried hold
     * the same time in last_seen_at; a row of that service and item type with an earlier time, or none, is no
     * longer listed. An older load never replaces a newer one.
     */
    @Insert("""
            INSERT INTO external_catalog_load (external_service_id, item_type_code, last_loaded_at)
            VALUES (#{externalServiceId}, #{itemTypeCode}, #{loadedAt})
            ON DUPLICATE KEY UPDATE
                last_loaded_at = GREATEST(last_loaded_at, VALUES(last_loaded_at))
            """)
    int recordCatalogLoad(@Param("externalServiceId") Integer externalServiceId,
                          @Param("itemTypeCode") String itemTypeCode,
                          @Param("loadedAt") ZonedDateTime loadedAt);

    @Select("""
            SELECT last_loaded_at
            FROM external_catalog_load
            WHERE external_service_id = #{externalServiceId}
              AND item_type_code = #{itemTypeCode}
            """)
    Optional<ZonedDateTime> findLastCatalogLoad(@Param("externalServiceId") Integer externalServiceId,
                                                @Param("itemTypeCode") String itemTypeCode);

    @Select("""
            SELECT COUNT(*)
            FROM external_catalog_item
            WHERE external_service_id = #{externalServiceId}
              AND item_type_code = #{itemTypeCode}
            """)
    int countByExternalServiceIdAndItemTypeCode(@Param("externalServiceId") Integer externalServiceId,
                                                @Param("itemTypeCode") String itemTypeCode);

    /** Items of a service and item type that the newest recorded load of that type did not carry. */
    @Select("""
            SELECT COUNT(*)
            FROM external_catalog_item eci
                     JOIN external_catalog_load ecl
                          ON ecl.external_service_id = eci.external_service_id
                              AND ecl.item_type_code = eci.item_type_code
            WHERE eci.external_service_id = #{externalServiceId}
              AND eci.item_type_code = #{itemTypeCode}
              AND (eci.last_seen_at IS NULL OR eci.last_seen_at < ecl.last_loaded_at)
            """)
    int countNoLongerListed(@Param("externalServiceId") Integer externalServiceId,
                            @Param("itemTypeCode") String itemTypeCode);
}
