package io.legohunter.data.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PriceStatusTest {

    @ParameterizedTest
    @EnumSource(PriceStatus.Code.class)
    void theCodeIsTheNameAndIsFoundAgainByIt(PriceStatus.Code status) {
        assertThat(status.code()).isEqualTo(status.name());
        assertThat(PriceStatus.Code.ofCode(status.code())).contains(status);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"unknown", "APPRAISED", " UNKNOWN"})
    void aCodeThatNamesNoKnownStatusGivesNone(String code) {
        assertThat(PriceStatus.Code.ofCode(code)).isEmpty();
    }

    @Test
    void onlyUnknownDoesNotGoWithAPrice() {
        assertThat(PriceStatus.Code.values())
                .filteredOn(status -> !status.goesWithPrice())
                .containsExactly(PriceStatus.Code.UNKNOWN);
    }

    @Test
    void onlyUnknownAndUnsplitGoWithoutAPrice() {
        assertThat(PriceStatus.Code.values())
                .filteredOn(PriceStatus.Code::goesWithoutPrice)
                .containsExactly(PriceStatus.Code.UNKNOWN, PriceStatus.Code.UNSPLIT);
    }
}
