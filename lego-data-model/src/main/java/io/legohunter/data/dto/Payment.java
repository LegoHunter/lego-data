package io.legohunter.data.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class Payment {
    private Long paymentId;
    private LocalDate paymentDate;
    private Long transactionId;
    /** The currency of {@link #amount}: what was paid. */
    private String currencyCode;
    /** The other party's currency. The same as {@link #currencyCode} when nothing was converted. */
    private String sellerCurrencyCode;
    /**
     * Units of the seller's currency per one unit of the currency paid; 1 when nothing was converted.
     * Computed from the two amounts when {@link #sellerAmount} is known, and then a figure for reading.
     */
    private BigDecimal exchangeRate;
    private BigDecimal amount;
    /**
     * What this payment settled in {@link #sellerCurrencyCode}, as the statement or invoice shows it.
     * Null on payments recorded before the column existed: there it is {@code amount x exchangeRate}.
     */
    private BigDecimal sellerAmount;
    private Integer paymentPlatformId;
    private String paymentPlatformTransactionId;
}
