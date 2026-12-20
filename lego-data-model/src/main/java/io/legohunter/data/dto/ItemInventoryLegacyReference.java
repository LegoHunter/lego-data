package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The trace from a migrated item back to the legacy database (HOMELAB-217).
 *
 * <p>The legacy migration gives every item a new uuid. BrickLink lots, Flickr albums and photo folders
 * still carry the legacy uuid, and lot adoption has to know which legacy BrickLink lot belongs to which
 * item. Both are looked up here. Only the migration writes rows; an item made in this system has none.
 *
 * <p>A row names what the item was made from, exactly one of two things: a legacy lot row
 * ({@link #legacyBlInventoryId}, with {@link #legacyUuid} and {@link #legacyBricklinkLotId}), or, for an
 * item that had no lot row, a legacy transaction line ({@link #legacyItemTransactionId}). The database
 * does not enforce "exactly one"; the migration does.
 *
 * <p>A legacy row with a quantity above 1 became several items. They share the row's id and uuid, and
 * {@link #unitNumber} tells them apart.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemInventoryLegacyReference {
    /** The first unit of a legacy row, and the only one where the row had a quantity of 1. */
    public static final int FIRST_UNIT = 1;

    private Integer itemInventoryId;
    /** Legacy {@code bricklink_inventory.bl_inventory_id}. Null when the item was made from a transaction line. */
    private Integer legacyBlInventoryId;
    /** Legacy {@code transaction_item.item_transaction_id}. Null when the item was made from a lot row. */
    private Integer legacyItemTransactionId;
    /** Which unit of the legacy row this item is, from 1. */
    private Integer unitNumber;
    /** The legacy lot row's uuid as it was: 32 hex characters, no hyphens. */
    private String legacyUuid;
    /** The id of the BrickLink lot the legacy system had for the lot row. A plain reference, not a listing. */
    private Long legacyBricklinkLotId;
}
