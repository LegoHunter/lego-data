package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalCatalogItem {
    private Integer externalCatalogItemId;
    private Integer externalServiceId;
    private String externalItemKey;
    private String externalUniqueKey;
    private String itemName;
    private String itemTypeCode;
    private String itemUrl;
    private Integer yearReleased;
    /** Start time of the catalog load that last carried this item. Null when no load has carried it yet. */
    private ZonedDateTime lastSeenAt;
    /**
     * True when the service no longer lists this item: a catalog load of its service and item type is
     * recorded and did not carry it. Such an item was renumbered or removed by the service. It stays in the
     * catalog so that existing links keep their history, but it cannot be listed and is not offered for a new
     * link. Read-only: computed on read, never written. Null when the item was not read from the database.
     */
    private Boolean noLongerListed;
    private ExternalService externalService;
    private Set<ExternalCategory> categories;
}


