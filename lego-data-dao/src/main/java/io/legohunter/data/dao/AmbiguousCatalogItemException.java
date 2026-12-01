package io.legohunter.data.dao;

import io.legohunter.data.dto.ExternalCatalogItem;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A catalog item was looked up by its key alone, and items of several item types share that key.
 *
 * <p>A catalog item is identified by service, item type and key. BrickLink numbers each item type on its own,
 * so set {@code 918-1} and gear item {@code 918-1} are different items. The caller has to name the item type.
 */
public class AmbiguousCatalogItemException extends RuntimeException {
    private final String externalItemKey;
    private final transient List<ExternalCatalogItem> candidates;

    public AmbiguousCatalogItemException(String externalItemKey, List<ExternalCatalogItem> candidates) {
        super("Item number %s is used by more than one item type: %s".formatted(externalItemKey, describe(candidates)));
        this.externalItemKey = externalItemKey;
        this.candidates = List.copyOf(candidates);
    }

    public String getExternalItemKey() {
        return externalItemKey;
    }

    /** The items that share the key, one per item type. */
    public List<ExternalCatalogItem> getCandidates() {
        return candidates;
    }

    /** The candidates as text: {@code S (Space Transport); G (Chevrolet - Tanker BP)}. */
    public String describeCandidates() {
        return describe(candidates);
    }

    private static String describe(List<ExternalCatalogItem> candidates) {
        return candidates.stream()
                .map(candidate -> "%s (%s)".formatted(candidate.getItemTypeCode(), candidate.getItemName()))
                .collect(Collectors.joining("; "));
    }
}
