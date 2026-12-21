package io.legohunter.data.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TransactionItem {
    private Long transactionItemId;
    private Long transactionId;
    private String transactionTypeCode;
    private Integer itemInventoryId;
    private String notes;
    /**
     * How good the price of this line is: the cost of an acquisition line or the revenue of a disposal line.
     * One of the codes of {@link PriceStatus}. Left null on an insert, the line gets
     * {@link PriceStatus.Code#TRANSACTION_PRICE}; left null on an update, the line keeps the status it has.
     */
    private String priceStatusCode;
}