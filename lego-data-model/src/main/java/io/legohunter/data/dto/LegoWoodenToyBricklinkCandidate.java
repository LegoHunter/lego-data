package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A BrickLink catalog item offered for a wooden toys catalog entry. The owner chooses; nothing is linked
 * from a candidate automatically.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegoWoodenToyBricklinkCandidate {
    /** A pair the owner has confirmed. */
    public static final String SOURCE_CONFIRMED = "CONFIRMED";
    /** A suggestion: BrickLink's item number equals the entry's Product Number. Not confirmed by anyone. */
    public static final String SOURCE_NUMBER_RULE = "NUMBER_RULE";

    /** {@link #SOURCE_CONFIRMED} or {@link #SOURCE_NUMBER_RULE}. Confirmed candidates come first. */
    private String source;
    private Integer bricklinkCatalogItemId;
    private String bricklinkItemNumber;
    private String bricklinkItemTypeCode;
    private String bricklinkItemName;
    private String bricklinkItemUrl;
    private Integer bricklinkYearReleased;
    /**
     * True when BrickLink no longer lists the item. Only a confirmed pair can say so: the number rule never
     * suggests such an item.
     */
    private Boolean noLongerListed;
    /** For a suggestion: whether BrickLink's release year is one of the entry's launch years. Null when confirmed. */
    private Boolean yearAgrees;
    /** For a confirmed pair: its id and the owner's note. */
    private Integer legoWoodenToyBricklinkPairId;
    private String note;
}
