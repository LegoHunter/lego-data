package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ItemInventoryLegacyReference;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Optional;

public interface ItemInventoryLegacyReferenceMapper {
    String ALL_COLUMNS = """
            iilr.item_inventory_id,
            iilr.legacy_bl_inventory_id,
            iilr.legacy_item_transaction_id,
            iilr.unit_number,
            iilr.legacy_uuid,
            iilr.legacy_bricklink_lot_id
            """;

    @Select("SELECT " + ALL_COLUMNS + " FROM item_inventory_legacy_reference iilr ORDER BY iilr.item_inventory_id")
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    List<ItemInventoryLegacyReference> findAll();

    @Select("SELECT " + ALL_COLUMNS + " FROM item_inventory_legacy_reference iilr WHERE iilr.item_inventory_id = #{itemInventoryId}")
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    Optional<ItemInventoryLegacyReference> findByItemInventoryId(@Param("itemInventoryId") Integer itemInventoryId);

    /** Every unit made from the legacy lot row with this uuid, the first unit first. */
    @Select("SELECT " + ALL_COLUMNS + """
            FROM item_inventory_legacy_reference iilr
            WHERE iilr.legacy_uuid = #{legacyUuid}
            ORDER BY iilr.unit_number
            """)
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    List<ItemInventoryLegacyReference> findByLegacyUuid(@Param("legacyUuid") String legacyUuid);

    @Select("SELECT " + ALL_COLUMNS + """
            FROM item_inventory_legacy_reference iilr
            WHERE iilr.legacy_uuid = #{legacyUuid}
              AND iilr.unit_number = #{unitNumber}
            """)
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    Optional<ItemInventoryLegacyReference> findByLegacyUuidAndUnitNumber(
            @Param("legacyUuid") String legacyUuid,
            @Param("unitNumber") Integer unitNumber
    );

    /** Every item that carries this legacy BrickLink lot id, the first unit first. */
    @Select("SELECT " + ALL_COLUMNS + """
            FROM item_inventory_legacy_reference iilr
            WHERE iilr.legacy_bricklink_lot_id = #{legacyBricklinkLotId}
            ORDER BY iilr.unit_number, iilr.item_inventory_id
            """)
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    List<ItemInventoryLegacyReference> findByLegacyBricklinkLotId(@Param("legacyBricklinkLotId") Long legacyBricklinkLotId);

    /** Every unit made from this legacy lot row, the first unit first. */
    @Select("SELECT " + ALL_COLUMNS + """
            FROM item_inventory_legacy_reference iilr
            WHERE iilr.legacy_bl_inventory_id = #{legacyBlInventoryId}
            ORDER BY iilr.unit_number
            """)
    @ResultMap("itemInventoryLegacyReferenceResultMap")
    List<ItemInventoryLegacyReference> findByLegacyBlInventoryId(@Param("legacyBlInventoryId") Integer legacyBlInventoryId);

    @Insert("""
            INSERT INTO item_inventory_legacy_reference (item_inventory_id,
                                                         legacy_bl_inventory_id,
                                                         legacy_item_transaction_id,
                                                         unit_number,
                                                         legacy_uuid,
                                                         legacy_bricklink_lot_id)
            VALUES (#{itemInventoryId},
                    #{legacyBlInventoryId},
                    #{legacyItemTransactionId},
                    COALESCE(#{unitNumber}, 1),
                    #{legacyUuid},
                    #{legacyBricklinkLotId})
            """)
    int insert(ItemInventoryLegacyReference itemInventoryLegacyReference);

    @Delete("DELETE FROM item_inventory_legacy_reference WHERE item_inventory_id = #{itemInventoryId}")
    int deleteByItemInventoryId(@Param("itemInventoryId") Integer itemInventoryId);
}
