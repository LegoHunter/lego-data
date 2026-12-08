package io.legohunter.data.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalServiceTest {
    @Test
    void theCatalogsThatIdentifyOwnedItemsAreBricklinkAndLego() {
        assertThat(Arrays.stream(ExternalService.Service.values()).filter(ExternalService.Service::identifiesOwnedItems))
                .containsExactlyInAnyOrder(ExternalService.Service.BRICKLINK, ExternalService.Service.LEGO);
    }

    @Test
    void aServiceIsFoundByItsId() {
        assertThat(ExternalService.Service.ofExternalServiceId(1)).contains(ExternalService.Service.LEGO);
        assertThat(ExternalService.Service.ofExternalServiceId(2)).contains(ExternalService.Service.BRICKLINK);
        assertThat(ExternalService.Service.ofExternalServiceId(4)).isEmpty();
        assertThat(ExternalService.Service.ofExternalServiceId(null)).isEmpty();
    }
}
