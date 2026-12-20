package io.legohunter.data.dao;

import io.legohunter.data.dto.ItemInventoryLegacyReference;
import io.legohunter.data.mybatis.mapper.ItemInventoryLegacyReferenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * The trace from a migrated item to the legacy row it was made from (HOMELAB-217). The database allows
 * one row per item and one item per unit of a legacy row, so a duplicate insert fails.
 */
@Component
@RequiredArgsConstructor
public class ItemInventoryLegacyReferenceDao {
    private final ItemInventoryLegacyReferenceMapper itemInventoryLegacyReferenceMapper;

    public List<ItemInventoryLegacyReference> findAll() {
        return itemInventoryLegacyReferenceMapper.findAll();
    }

    public Optional<ItemInventoryLegacyReference> findByItemInventoryId(Integer itemInventoryId) {
        return itemInventoryLegacyReferenceMapper.findByItemInventoryId(itemInventoryId);
    }

    /** Every unit made from the legacy lot row with this uuid, the first unit first. */
    public List<ItemInventoryLegacyReference> findByLegacyUuid(String legacyUuid) {
        return itemInventoryLegacyReferenceMapper.findByLegacyUuid(legacyUuid);
    }

    public Optional<ItemInventoryLegacyReference> findByLegacyUuidAndUnitNumber(String legacyUuid, Integer unitNumber) {
        return itemInventoryLegacyReferenceMapper.findByLegacyUuidAndUnitNumber(legacyUuid, unitNumber);
    }

    /** Every item that carries this legacy BrickLink lot id, the first unit first. */
    public List<ItemInventoryLegacyReference> findByLegacyBricklinkLotId(Long legacyBricklinkLotId) {
        return itemInventoryLegacyReferenceMapper.findByLegacyBricklinkLotId(legacyBricklinkLotId);
    }

    /** Every unit made from this legacy lot row, the first unit first. */
    public List<ItemInventoryLegacyReference> findByLegacyBlInventoryId(Integer legacyBlInventoryId) {
        return itemInventoryLegacyReferenceMapper.findByLegacyBlInventoryId(legacyBlInventoryId);
    }

    public ItemInventoryLegacyReference insert(ItemInventoryLegacyReference itemInventoryLegacyReference) {
        itemInventoryLegacyReferenceMapper.insert(itemInventoryLegacyReference);
        return findByItemInventoryId(itemInventoryLegacyReference.getItemInventoryId()).orElseThrow();
    }

    public int deleteByItemInventoryId(Integer itemInventoryId) {
        return itemInventoryLegacyReferenceMapper.deleteByItemInventoryId(itemInventoryId);
    }
}
