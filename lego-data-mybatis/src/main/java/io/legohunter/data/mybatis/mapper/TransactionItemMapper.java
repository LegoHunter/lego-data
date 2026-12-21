package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.TransactionItem;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

/**
 * The selects list their columns in the order of the fields of {@link TransactionItem}: MyBatis builds the
 * row through the constructor of that class, which takes the fields in their order.
 */
public interface TransactionItemMapper {
    @Insert("""
            insert into transaction_item (transaction_id, transaction_type_code, notes, item_inventory_id, price_status_code)
            values (#{transactionId}, #{transactionTypeCode}, #{notes}, #{itemInventoryId},
                    coalesce(#{priceStatusCode}, 'TRANSACTION_PRICE'))
            """)
    @Options(useGeneratedKeys = true, keyProperty = "transactionItemId")
    void insert(TransactionItem transactionItem);

    @Insert("""
            insert into transaction_item (transaction_item_id, transaction_id, transaction_type_code, notes, item_inventory_id,
                                          price_status_code)
            values (#{transactionItemId}, #{transactionId}, #{transactionTypeCode}, #{notes}, #{itemInventoryId},
                    coalesce(#{priceStatusCode}, 'TRANSACTION_PRICE'))
            """)
    void migrate(TransactionItem transactionItem);

    @Update("""
            update transaction_item set 
            notes = #{notes},
            transaction_type_code = #{transactionTypeCode},
            price_status_code = coalesce(#{priceStatusCode}, price_status_code)
            where transaction_item_id = #{transactionItemId}
            """)
    void update(TransactionItem transactionItem);

    @Delete("""
            delete from transaction_item where transaction_item_id = #{transactionItemId}
            """)
    void delete(TransactionItem transactionItem);

    @Select("""
            select transaction_item_id,
                   transaction_id,
                   transaction_type_code,
                   item_inventory_id,
                   notes,
                   price_status_code
            from transaction_item
            """)
    @ResultMap("transactionItemResultMap")
    List<TransactionItem> findAll();

    @Select("""
            select transaction_item_id,
                   transaction_id,
                   transaction_type_code,
                   item_inventory_id,
                   notes,
                   price_status_code
            from transaction_item
            where transaction_id = #{transactionId}
            order by transaction_item_id
            """)
    @ResultMap("transactionItemResultMap")
    List<TransactionItem> findByTransactionId(Long transactionId);

    @Select("""
            select transaction_item_id,
                   transaction_id,
                   transaction_type_code,
                   item_inventory_id,
                   notes,
                   price_status_code
            from transaction_item
            where item_inventory_id = #{itemInventoryId}
            order by transaction_item_id
            """)
    @ResultMap("transactionItemResultMap")
    List<TransactionItem> findByItemInventoryId(Integer itemInventoryId);

    @Select("""
            select transaction_item_id,
                   transaction_id,
                   transaction_type_code,
                   item_inventory_id,
                   notes,
                   price_status_code
            from transaction_item
            where transaction_item_id = #{transactionItemId}
            """)
    @ResultMap("transactionItemResultMap")
    Optional<TransactionItem> findById(Long transactionItemId);
}
