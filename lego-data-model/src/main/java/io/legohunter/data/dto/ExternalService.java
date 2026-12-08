package io.legohunter.data.dto;

import lombok.Data;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

@Data
public class ExternalService {
    private Integer externalServiceId;
    private String serviceCode;
    private String displayName;
    private String serviceUrl;
    private Integer externalServiceTypeId;
    private ExternalServiceType externalServiceType;
    private Set<ExternalServiceCapability> capabilities;

    @Getter
    public enum Service {
        /** LEGO itself. Its catalog is the wooden toys catalog from lego.com: entries have item type W (HOMELAB-157). */
        LEGO(1, "LEGO"),
        BRICKLINK(2, "BRICKLINK"),
        EBAY(3, "EBAY"),
        REBRICKABLE(9, "REBRICKABLE"),
        FLICKR(10, "FLICKR");

        private final Integer externalServiceId;
        private final String serviceCode;

        Service(Integer externalServiceId, String serviceCode) {
            this.externalServiceId = externalServiceId;
            this.serviceCode = serviceCode;
        }

        /**
         * Whether an entry of this service's catalog can identify an owned item, as the item's primary
         * catalog link. BrickLink identifies sets and other LEGO items; LEGO identifies wooden toys.
         * Every other service is a marketplace, an image host or a catalog used for reference only.
         */
        public boolean identifiesOwnedItems() {
            return this == BRICKLINK || this == LEGO;
        }

        /** The service with this id, or empty when the id is null or names no known service. */
        public static Optional<Service> ofExternalServiceId(Integer externalServiceId) {
            return Arrays.stream(values())
                    .filter(service -> service.externalServiceId.equals(externalServiceId))
                    .findFirst();
        }
    }
}
