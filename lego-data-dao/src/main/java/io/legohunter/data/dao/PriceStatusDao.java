package io.legohunter.data.dao;

import io.legohunter.data.dto.PriceStatus;
import io.legohunter.data.mybatis.mapper.PriceStatusMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/** The price statuses: how good a recorded price is. The rows come from the database deployer. */
@Component
@RequiredArgsConstructor
public class PriceStatusDao {
    private final PriceStatusMapper priceStatusMapper;

    public Set<PriceStatus> findAll() {
        return priceStatusMapper.findAll();
    }

    public Optional<PriceStatus> findByPriceStatusCode(final String priceStatusCode) {
        return priceStatusMapper.findByPriceStatusCode(priceStatusCode);
    }

    public PriceStatus insert(PriceStatus priceStatus) {
        priceStatusMapper.insert(priceStatus);
        return priceStatus;
    }

    public PriceStatus update(PriceStatus priceStatus) {
        priceStatusMapper.update(priceStatus);
        return findByPriceStatusCode(priceStatus.getPriceStatusCode()).orElseThrow();
    }

    public void delete(String priceStatusCode) {
        priceStatusMapper.delete(priceStatusCode);
    }
}
