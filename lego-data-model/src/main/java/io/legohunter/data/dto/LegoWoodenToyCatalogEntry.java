package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * A wooden toys catalog entry as a search returns it: enough to tell one entry from another and to name
 * it when an owned item is recorded against it.
 *
 * <p>The key is what identifies the entry. Product Number does not: LEGO reused numbers, so one number
 * can return several entries, told apart by title and years.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegoWoodenToyCatalogEntry {
    private Integer externalCatalogItemId;
    /** {@code external_item_key}: the entry's lego.com address slug, or the key chosen for a custom entry. */
    private String externalItemKey;
    /** {@link LegoWoodenToyCatalogItem#SOURCE_LEGO_COM} or {@link LegoWoodenToyCatalogItem#SOURCE_CUSTOM}. */
    private String entrySource;
    private String productNumber;
    private String alternateNumberText;
    private String originalTitle;
    private String englishTitle;
    private String launchYearText;
    private String exitYearText;
    private String averageSizeText;
    private String seriesText;
    /** How many pictures the entry has. The pictures themselves are not part of a search result. */
    private Integer imageCount;
    /**
     * The BrickLink items offered for the entry: pairs the owner has confirmed first, then what the number
     * rule suggests. Not read by the search itself: null unless the caller filled it from
     * {@code LegoWoodenToyBricklinkPairDao.findCandidates}.
     */
    private List<LegoWoodenToyBricklinkCandidate> bricklinkCandidates;
}
