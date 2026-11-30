package io.legohunter.data.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * Search filters plus offset pagination controls for owned inventory queries.
 * Service callers should validate the supported limit range before invoking DAO search.
 */
@Data
@Builder
public class ItemInventorySearchCriteria {
    /**
     * A catalog item's key (a BrickLink item number such as {@code 7750-1}), or the Product Number of a
     * LEGO wooden toys catalog entry. Selects items that have a link to such a catalog item.
     */
    private String itemNumber;
    /**
     * The catalog the item number belongs to, as an external service code ({@code BRICKLINK},
     * {@code LEGO}). Optional: without it the item number is matched in every catalog. On its own it
     * selects items that have a link in that catalog.
     */
    private String catalogServiceCode;
    private String description;
    private Integer boxNumber;
    private String inventoryStateCode;
    private String saleIntentCode;
    private Boolean active;
    private String newOrUsed;
    private String completeness;
    private String itemConditionCode;
    private String boxConditionCode;
    private String instructionsConditionCode;
    private LocalDate transactionDateFrom;
    private LocalDate transactionDateTo;
    @Builder.Default
    private Integer limit = 100;
    @Builder.Default
    private Integer offset = 0;
}
