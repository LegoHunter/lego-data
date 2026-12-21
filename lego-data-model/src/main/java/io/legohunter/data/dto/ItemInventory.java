package io.legohunter.data.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.Set;

@Data
public class ItemInventory {
    private Integer itemInventoryId;
    private String uuid;
    private Integer boxNumber;
    /**
     * The item's place in its storage box. With {@link #boxNumber} it is the key of the item's row in the
     * box index ({@code inventory_index}). Null when the item has no place there.
     */
    private Integer boxIndex;
    private BigDecimal purchasePrice;
    /**
     * How good {@link #purchasePrice} is. One of the codes of {@link PriceStatus}. An item that has an
     * acquisition line has the status of that line. Left null on an insert, the item gets
     * {@link PriceStatus.Code#UNKNOWN}; left null on an update, the item keeps the status it has.
     */
    private String priceStatusCode;
    private String description;
    /** The owner's internal notes. Never shown to a buyer: text for buyers is built from {@link #description}. */
    private String internalNotes;
    private Boolean active;
    private Boolean forSale;
    private String newOrUsed;
    private String completeness;
    private Integer itemConditionId;
    private Integer boxConditionId;
    private Integer instructionsConditionId;
    private Boolean sealed;
    private Boolean builtOnce;
    private String inventoryStateCode;
    private ZonedDateTime inventoryStateChangedAt;
    private String saleIntentCode;
    private ZonedDateTime saleIntentUpdatedAt;
    private String saleIntentNote;
    private Set<ItemInventoryExternalCatalogItem> externalCatalogItems;
}
