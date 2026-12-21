package io.legohunter.data.mybatis.mapper;

import io.legohunter.data.dto.PriceStatus;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Optional;
import java.util.Set;

public interface PriceStatusMapper {
    @Select("""
            SELECT price_status_code,
                   price_status_name,
                   price_status_description
            FROM price_status
            """)
    @ResultMap("priceStatusResultMap")
    Set<PriceStatus> findAll();

    @Select("""
            SELECT price_status_code,
                   price_status_name,
                   price_status_description
            FROM price_status
            WHERE price_status_code = #{priceStatusCode}
            """)
    @ResultMap("priceStatusResultMap")
    Optional<PriceStatus> findByPriceStatusCode(String priceStatusCode);

    @Insert("""
            INSERT INTO price_status (price_status_code,
                                      price_status_name,
                                      price_status_description)
            VALUES (#{priceStatusCode},
                    #{priceStatusName},
                    #{priceStatusDescription})
            """)
    int insert(PriceStatus priceStatus);

    @Update("""
            UPDATE price_status
            SET price_status_name = #{priceStatusName},
                price_status_description = #{priceStatusDescription}
            WHERE price_status_code = #{priceStatusCode}
            """)
    int update(PriceStatus priceStatus);

    @Delete("""
            DELETE FROM price_status
            WHERE price_status_code = #{priceStatusCode}
            """)
    int delete(String priceStatusCode);
}
