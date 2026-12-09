package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * An owned wooden toy with one of its BrickLink catalog links, or with none: then the BrickLink fields are
 * null. An item with several BrickLink links gives one of these per link.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegoWoodenToyOwnedBricklinkLink {
    private Integer itemInventoryId;
    private Integer woodenToyCatalogItemId;
    private String woodenToyKey;
    private Integer bricklinkCatalogItemId;
    private String bricklinkItemNumber;
    private Boolean bricklinkNoLongerListed;
}
