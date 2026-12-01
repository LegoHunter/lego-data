package io.legohunter.data.dao;

import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.mybatis.mapper.ExternalCatalogItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ExternalCatalogItemDao {
    private final ExternalCatalogItemMapper externalCatalogItemMapper;

    public Set<ExternalCatalogItem> findAll() {
        return externalCatalogItemMapper.findAll();
    }

    public Optional<ExternalCatalogItem> findByExternalCatalogItemId(Integer externalCatalogItemId) {
        return externalCatalogItemMapper.findByExternalCatalogItemId(externalCatalogItemId);
    }

    /**
     * The one item of a service with this key.
     *
     * <p>A catalog item is identified by service, item type and key, so a key can name one item per item type.
     * When it names several, nothing here can say which one is meant.
     *
     * @throws AmbiguousCatalogItemException when items of several item types share the key
     */
    public Optional<ExternalCatalogItem> findByExternalServiceIdAndExternalItemKey(Integer externalServiceId, String externalItemKey) {
        List<ExternalCatalogItem> items = findAllByExternalServiceIdAndExternalItemKey(externalServiceId, externalItemKey);
        if (items.size() > 1) {
            throw new AmbiguousCatalogItemException(externalItemKey, items);
        }
        return items.stream().findFirst();
    }

    /** Every item of a service with this key: one per item type that uses it, ordered by item type. */
    public List<ExternalCatalogItem> findAllByExternalServiceIdAndExternalItemKey(Integer externalServiceId, String externalItemKey) {
        return externalCatalogItemMapper.findAllByExternalServiceIdAndExternalItemKey(externalServiceId, externalItemKey);
    }

    /**
     * The item with this key, of the given item type when one is given.
     *
     * @param itemTypeCode the item type, or null or blank when the caller does not know it
     * @throws AmbiguousCatalogItemException when no item type is given and items of several types share the key
     */
    public Optional<ExternalCatalogItem> findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
            Integer externalServiceId, String itemTypeCode, String externalItemKey) {
        if (itemTypeCode == null || itemTypeCode.isBlank()) {
            return findByExternalServiceIdAndExternalItemKey(externalServiceId, externalItemKey);
        }
        return externalCatalogItemMapper.findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
                externalServiceId, itemTypeCode.trim(), externalItemKey);
    }

    public Optional<ExternalCatalogItem> findByExternalServiceIdAndExternalUniqueKey(Integer externalServiceId, String externalUniqueKey) {
        return externalCatalogItemMapper.findByExternalServiceIdAndExternalUniqueKey(externalServiceId, externalUniqueKey);
    }

    public ExternalCatalogItem insert(ExternalCatalogItem externalCatalogItem) {
        externalCatalogItemMapper.insert(externalCatalogItem);
        return externalCatalogItem;
    }

    public ExternalCatalogItem update(ExternalCatalogItem externalCatalogItem) {
        externalCatalogItemMapper.update(externalCatalogItem);
        return findByExternalCatalogItemId(externalCatalogItem.getExternalCatalogItemId()).orElseThrow();
    }

    public void delete(Integer externalCatalogItemId) {
        externalCatalogItemMapper.delete(externalCatalogItemId);
    }

    public ExternalCatalogItem upsert(ExternalCatalogItem externalCatalogItem) {
        externalCatalogItemMapper.upsert(externalCatalogItem);
        if (externalCatalogItem.getExternalCatalogItemId() != null) {
            return findByExternalCatalogItemId(externalCatalogItem.getExternalCatalogItemId()).orElseThrow();
        }
        return findByExternalServiceIdAndItemTypeCodeAndExternalItemKey(
                externalCatalogItem.getExternalServiceId(),
                externalCatalogItem.getItemTypeCode(),
                externalCatalogItem.getExternalItemKey()
        ).or(() -> findByExternalServiceIdAndExternalUniqueKey(
                externalCatalogItem.getExternalServiceId(),
                externalCatalogItem.getExternalUniqueKey()
        )).orElseThrow();
    }
}
