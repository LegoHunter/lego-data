package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.ItemInventory;
import io.legohunter.data.dto.ItemInventoryLegacyReference;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperIntegrationTest
class ItemInventoryLegacyReferenceMapperTest extends MapperTestSupport {
    private static final String UUID_A = "0123456789abcdef0123456789abcdef";
    private static final String UUID_B = "fedcba9876543210fedcba9876543210";

    @Test
    void insertThenFindByItemUuidUnitLotIdAndLotRowThenDelete() {
        ItemInventory firstUnit = insertItemInventory("legacy-reference-first-unit");
        ItemInventory secondUnit = insertItemInventory("legacy-reference-second-unit");
        ItemInventory other = insertItemInventory("legacy-reference-other");

        // Inserted out of order, to show the finders sort by unit.
        itemInventoryLegacyReferenceMapper.insert(lotRow(secondUnit, 28, 2, UUID_A, null));
        itemInventoryLegacyReferenceMapper.insert(lotRow(firstUnit, 28, 1, UUID_A, 123456789012L));
        itemInventoryLegacyReferenceMapper.insert(lotRow(other, 30, null, UUID_B, 385708050L));

        assertThat(itemInventoryLegacyReferenceMapper.findByItemInventoryId(firstUnit.getItemInventoryId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getLegacyBlInventoryId()).isEqualTo(28);
                    assertThat(found.getLegacyItemTransactionId()).isNull();
                    assertThat(found.getUnitNumber()).isEqualTo(1);
                    assertThat(found.getLegacyUuid()).isEqualTo(UUID_A);
                    assertThat(found.getLegacyBricklinkLotId()).isEqualTo(123456789012L);
                });
        // A row inserted without a unit number is the first unit.
        assertThat(itemInventoryLegacyReferenceMapper.findByItemInventoryId(other.getItemInventoryId()))
                .hasValueSatisfying(found -> assertThat(found.getUnitNumber()).isEqualTo(ItemInventoryLegacyReference.FIRST_UNIT));

        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyUuid(UUID_A))
                .extracting(ItemInventoryLegacyReference::getItemInventoryId)
                .containsExactly(firstUnit.getItemInventoryId(), secondUnit.getItemInventoryId());
        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyUuid("00000000000000000000000000000000")).isEmpty();

        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyUuidAndUnitNumber(UUID_A, 2))
                .hasValueSatisfying(found -> assertThat(found.getItemInventoryId()).isEqualTo(secondUnit.getItemInventoryId()));
        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyUuidAndUnitNumber(UUID_A, 3)).isEmpty();

        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyBricklinkLotId(123456789012L))
                .extracting(ItemInventoryLegacyReference::getItemInventoryId)
                .containsExactly(firstUnit.getItemInventoryId());
        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyBricklinkLotId(1L)).isEmpty();

        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyBlInventoryId(28))
                .extracting(ItemInventoryLegacyReference::getUnitNumber)
                .containsExactly(1, 2);
        assertThat(itemInventoryLegacyReferenceMapper.findAll())
                .extracting(ItemInventoryLegacyReference::getItemInventoryId)
                .containsExactly(firstUnit.getItemInventoryId(), secondUnit.getItemInventoryId(), other.getItemInventoryId());

        assertThat(itemInventoryLegacyReferenceMapper.deleteByItemInventoryId(secondUnit.getItemInventoryId())).isOne();
        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyUuid(UUID_A)).hasSize(1);
        assertThat(itemInventoryLegacyReferenceMapper.deleteByItemInventoryId(secondUnit.getItemInventoryId())).isZero();
    }

    @Test
    void anItemMadeFromATransactionLineHasNoLotRowUuidOrLotId() {
        ItemInventory item = insertItemInventory("legacy-reference-line");
        ItemInventory another = insertItemInventory("legacy-reference-line-another");

        itemInventoryLegacyReferenceMapper.insert(line(item, 501, 1));
        // Several rows without a lot row do not collide on the lot row key.
        itemInventoryLegacyReferenceMapper.insert(line(another, 502, 1));

        assertThat(itemInventoryLegacyReferenceMapper.findByItemInventoryId(item.getItemInventoryId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.getLegacyItemTransactionId()).isEqualTo(501);
                    assertThat(found.getLegacyBlInventoryId()).isNull();
                    assertThat(found.getLegacyUuid()).isNull();
                    assertThat(found.getLegacyBricklinkLotId()).isNull();
                    assertThat(found.getUnitNumber()).isEqualTo(1);
                });
    }

    @Test
    void oneUnitOfALegacyRowBelongsToOneItem() {
        ItemInventory first = insertItemInventory("legacy-reference-dup-first");
        ItemInventory second = insertItemInventory("legacy-reference-dup-second");
        ItemInventory third = insertItemInventory("legacy-reference-dup-third");
        ItemInventory fourth = insertItemInventory("legacy-reference-dup-fourth");
        itemInventoryLegacyReferenceMapper.insert(lotRow(first, 28, 1, UUID_A, 111L));
        itemInventoryLegacyReferenceMapper.insert(line(third, 501, 1));

        assertThatThrownBy(() -> itemInventoryLegacyReferenceMapper.insert(lotRow(second, 28, 1, UUID_A, 111L)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> itemInventoryLegacyReferenceMapper.insert(line(fourth, 501, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);

        // The next unit of the same legacy row is allowed.
        itemInventoryLegacyReferenceMapper.insert(lotRow(second, 28, 2, UUID_A, null));
        assertThat(itemInventoryLegacyReferenceMapper.findByLegacyBlInventoryId(28)).hasSize(2);
    }

    @Test
    void anItemHasAtMostOneReferenceAndMustExist() {
        ItemInventory item = insertItemInventory("legacy-reference-one-per-item");
        itemInventoryLegacyReferenceMapper.insert(lotRow(item, 28, 1, UUID_A, 111L));

        assertThatThrownBy(() -> itemInventoryLegacyReferenceMapper.insert(lotRow(item, 30, 1, UUID_B, 222L)))
                .isInstanceOf(DataIntegrityViolationException.class);

        ItemInventory missing = new ItemInventory();
        missing.setItemInventoryId(987654);
        assertThatThrownBy(() -> itemInventoryLegacyReferenceMapper.insert(lotRow(missing, 43, 1, UUID_B, 333L)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anItemWithAReferenceCannotBeDeleted() {
        ItemInventory item = insertItemInventory("legacy-reference-restrict");
        itemInventoryLegacyReferenceMapper.insert(lotRow(item, 28, 1, UUID_A, 111L));

        assertThatThrownBy(() -> itemInventoryMapper.delete(item.getItemInventoryId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static ItemInventoryLegacyReference lotRow(ItemInventory item, int legacyBlInventoryId, Integer unitNumber,
                                                       String legacyUuid, Long legacyBricklinkLotId) {
        return ItemInventoryLegacyReference.builder()
                .itemInventoryId(item.getItemInventoryId())
                .legacyBlInventoryId(legacyBlInventoryId)
                .unitNumber(unitNumber)
                .legacyUuid(legacyUuid)
                .legacyBricklinkLotId(legacyBricklinkLotId)
                .build();
    }

    private static ItemInventoryLegacyReference line(ItemInventory item, int legacyItemTransactionId, int unitNumber) {
        return ItemInventoryLegacyReference.builder()
                .itemInventoryId(item.getItemInventoryId())
                .legacyItemTransactionId(legacyItemTransactionId)
                .unitNumber(unitNumber)
                .build();
    }
}
