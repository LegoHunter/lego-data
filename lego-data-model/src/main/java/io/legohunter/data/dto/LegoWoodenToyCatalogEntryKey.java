package io.legohunter.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * How a wooden toys catalog entry is identified (HOMELAB-165): its row id, its key (the lego.com address slug) and
 * its stable id on lego.com. Read for every entry of one source, to tell which entries a capture no longer lists.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegoWoodenToyCatalogEntryKey {
    private Integer externalCatalogItemId;
    /** {@code external_item_key}: the entry's address slug. */
    private String externalItemKey;
    /** {@code external_unique_key}: LEGO's id of the entry. Null for a custom entry. */
    private String externalUniqueKey;
}
