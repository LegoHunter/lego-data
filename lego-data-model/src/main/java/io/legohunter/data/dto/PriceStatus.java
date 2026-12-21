package io.legohunter.data.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Says how good a recorded price is. A row of the lookup table {@code price_status}.
 *
 * <p>Two columns refer to it: {@code transaction_item.price_status_code} describes the cost of an
 * acquisition line or the revenue of a disposal line, and {@code item_inventory.price_status_code}
 * describes {@code item_inventory.purchase_price} of the same row. An item that has an acquisition line
 * has the status of that line.
 */
@Data
@Builder
public class PriceStatus {
    /** From a document or the owner's own record of the transaction. */
    public static final String TRANSACTION_PRICE = "TRANSACTION_PRICE";
    /** The total of a lot is known and the owner set this line's share of it. */
    public static final String ALLOCATED = "ALLOCATED";
    /** The owner's estimate, with no document behind it. */
    public static final String ESTIMATED = "ESTIMATED";
    /** A published list price. Not proof of what was paid. */
    public static final String CATALOG_PRICE = "CATALOG_PRICE";
    /** Not known. No price is stored with it, and never 0.00. */
    public static final String UNKNOWN = "UNKNOWN";
    /** Part of a lot whose total is known and has not been split over its lines yet. */
    public static final String UNSPLIT = "UNSPLIT";

    private String priceStatusCode;
    private String priceStatusName;
    private String priceStatusDescription;
}
