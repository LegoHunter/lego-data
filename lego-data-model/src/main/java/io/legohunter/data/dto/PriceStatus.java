package io.legohunter.data.dto;

import java.util.Arrays;
import java.util.Optional;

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
    private String priceStatusCode;
    private String priceStatusName;
    private String priceStatusDescription;

    /**
     * The price statuses the code knows by name. The name of a constant is the code stored in
     * {@code price_status.price_status_code}.
     *
     * <p>The columns and the fields that hold a status stay text: {@code price_status} is a lookup table, and
     * a row added to it must not break a program that was built before the row existed. Code that decides
     * something by status uses this enum, through {@link #ofCode(String)}.
     */
    public enum Code {
        /** From a document or the owner's own record of the transaction. */
        TRANSACTION_PRICE,
        /** The total of a lot is known and the owner set this line's share of it. */
        ALLOCATED,
        /** The owner's estimate, with no document behind it. */
        ESTIMATED,
        /** A published list price. Not proof of what was paid. */
        CATALOG_PRICE,
        /** Not known. No price is stored with it, and never 0.00. */
        UNKNOWN,
        /** Part of a lot whose total is known and has not been split over its lines yet. */
        UNSPLIT;

        /** The code as stored in the database. */
        public String code() {
            return name();
        }

        /** Whether this status may stand on a line or an item that has a price. Only {@link #UNKNOWN} may not. */
        public boolean goesWithPrice() {
            return this != UNKNOWN;
        }

        /**
         * Whether this status may stand on a line or an item that has no price: {@link #UNKNOWN}, and
         * {@link #UNSPLIT}, whose lot is not split yet. Every other status describes a stored price.
         */
        public boolean goesWithoutPrice() {
            return this == UNKNOWN || this == UNSPLIT;
        }

        /** The status with this code, or empty when the code is null or names no status known here. */
        public static Optional<Code> ofCode(String code) {
            return Arrays.stream(values())
                    .filter(known -> known.name().equals(code))
                    .findFirst();
        }
    }
}
