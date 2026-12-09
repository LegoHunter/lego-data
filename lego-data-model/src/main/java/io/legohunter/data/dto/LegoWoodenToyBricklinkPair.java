package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

/**
 * A pair the owner has confirmed between a wooden toys catalog entry and a BrickLink catalog item.
 *
 * <p>BrickLink names most early wooden trains with invented keys, so no rule finds the item from LEGO's entry;
 * the owner says which is which, once. Many to many: one entry can have several BrickLink items and one
 * BrickLink item can belong to several entries. A pair links no owned item.
 *
 * <p>Only the two ids and the note are written. The other fields describe the two sides and are read-only.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegoWoodenToyBricklinkPair {
    private Integer legoWoodenToyBricklinkPairId;
    private Integer woodenToyCatalogItemId;
    private Integer bricklinkCatalogItemId;
    /** Which version of the toy the BrickLink item is, or why the two are paired. */
    private String note;
    private ZonedDateTime confirmedAt;

    private String woodenToyKey;
    private String woodenToyProductNumber;
    private String woodenToyEnglishTitle;
    private String woodenToyLaunchYearText;

    private String bricklinkItemNumber;
    private String bricklinkItemTypeCode;
    private String bricklinkItemName;
    private String bricklinkItemUrl;
    private Integer bricklinkYearReleased;
    /** True when BrickLink no longer lists the item: it was renumbered or removed. */
    private Boolean bricklinkNoLongerListed;
}
