package io.legohunter.data.bricklink;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BricklinkInventoryColorPolicyTest {
    @Test
    void resolvesMissingSetColorToNotApplicable() {
        assertThat(BricklinkInventoryColorPolicy.resolve("SET", null))
                .isEqualTo(new BricklinkInventoryColorPolicy.Resolution(true, 0, null, null));
    }

    @Test
    void acceptsSetAliasWithNotApplicableColor() {
        assertThat(BricklinkInventoryColorPolicy.resolve("s", 0).valid()).isTrue();
    }

    @Test
    void rejectsColoredSet() {
        BricklinkInventoryColorPolicy.Resolution result = BricklinkInventoryColorPolicy.resolve("SET", 1);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(BricklinkInventoryColorPolicy.INVALID_COLOR_ID);
    }

    @Test
    void gearAndBooksNeedNoColorAndMayHaveOne() {
        for (String itemType : new String[]{"G", "gear", "B", "BOOK"}) {
            assertThat(BricklinkInventoryColorPolicy.resolve(itemType, null))
                    .isEqualTo(new BricklinkInventoryColorPolicy.Resolution(true, 0, null, null));
            assertThat(BricklinkInventoryColorPolicy.resolve(itemType, 0).effectiveColorId()).isZero();
            assertThat(BricklinkInventoryColorPolicy.resolve(itemType, 5).effectiveColorId()).isEqualTo(5);
            assertThat(BricklinkInventoryColorPolicy.resolve(itemType, -1).errorCode())
                    .isEqualTo(BricklinkInventoryColorPolicy.INVALID_COLOR_ID);
        }
    }

    @Test
    void requiresPositiveColorForColorSpecificItemType() {
        assertThat(BricklinkInventoryColorPolicy.resolve("PART", null).errorCode())
                .isEqualTo(BricklinkInventoryColorPolicy.MISSING_COLOR_ID);
        assertThat(BricklinkInventoryColorPolicy.resolve("P", 0).errorCode())
                .isEqualTo(BricklinkInventoryColorPolicy.INVALID_COLOR_ID);
        assertThat(BricklinkInventoryColorPolicy.resolve("PART", 5).effectiveColorId()).isEqualTo(5);
    }
}
