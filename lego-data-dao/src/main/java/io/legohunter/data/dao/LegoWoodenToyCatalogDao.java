package io.legohunter.data.dao;

import io.legohunter.data.dto.LegoWoodenToyCatalogEntry;
import io.legohunter.data.dto.LegoWoodenToyCatalogEntryKey;
import io.legohunter.data.dto.LegoWoodenToyCatalogItem;
import io.legohunter.data.dto.LegoWoodenToyCatalogItemImage;
import io.legohunter.data.mybatis.mapper.LegoWoodenToyCatalogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * LEGO's wooden toys catalog: the detail row of a catalog entry and its pictures (HOMELAB-157).
 *
 * <p>The entry itself is an {@code external_catalog_item} of the LEGO service with item type
 * {@link LegoWoodenToyCatalogItem#ITEM_TYPE_CODE}; write that row first with {@link ExternalCatalogItemDao}.
 */
@Component
@RequiredArgsConstructor
public class LegoWoodenToyCatalogDao {
    private final LegoWoodenToyCatalogMapper legoWoodenToyCatalogMapper;

    /** Inserts the detail row of a catalog entry, or replaces its fields when the entry already has one. */
    public LegoWoodenToyCatalogItem upsertItem(LegoWoodenToyCatalogItem item) {
        legoWoodenToyCatalogMapper.upsertItem(item);
        return legoWoodenToyCatalogMapper.findItem(item.getExternalCatalogItemId()).orElse(item);
    }

    public Optional<LegoWoodenToyCatalogItem> findItem(Integer externalCatalogItemId) {
        return legoWoodenToyCatalogMapper.findItem(externalCatalogItemId);
    }

    /** Every entry that carries the Product Number. More than one is normal: LEGO reused numbers. */
    public List<LegoWoodenToyCatalogItem> findItemsByProductNumber(String productNumber) {
        return legoWoodenToyCatalogMapper.findItemsByProductNumber(productNumber);
    }

    /**
     * Entries by Product Number, by words of a title, or both; a blank value is not a filter. The number
     * must match in full, ignoring case; the title text may appear anywhere in the English or the
     * original title. At most {@code limit} entries, ordered by number and launch year.
     */
    public List<LegoWoodenToyCatalogEntry> searchEntries(String productNumber, String title, int limit) {
        return legoWoodenToyCatalogMapper.searchEntries(trimToNull(productNumber), trimToNull(title), limit);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public int countItemsBySource(String entrySource) {
        return legoWoodenToyCatalogMapper.countItemsBySource(entrySource);
    }

    /**
     * Id, key and stable id of every entry of one source, in key order. A load passes
     * {@link LegoWoodenToyCatalogItem#SOURCE_LEGO_COM} to find the entries a capture no longer lists.
     */
    public List<LegoWoodenToyCatalogEntryKey> findEntryKeys(String entrySource) {
        return legoWoodenToyCatalogMapper.findEntryKeysBySource(entrySource);
    }

    /**
     * Moves one picture within its entry, but only if it has the given source: a load passes
     * {@link LegoWoodenToyCatalogItemImage#SOURCE_LEGO_COM} and so can never move a custom picture.
     * True when the picture was moved.
     */
    public boolean updateImageSortOrder(Long imageId, String imageSource, int sortOrder) {
        return legoWoodenToyCatalogMapper.updateImageSortOrder(imageId, imageSource, sortOrder) == 1;
    }

    /** Stores a picture with its bytes and sets its generated id. The same bytes cannot be stored twice for one entry. */
    public LegoWoodenToyCatalogItemImage insertImage(LegoWoodenToyCatalogItemImage image) {
        legoWoodenToyCatalogMapper.insertImage(image);
        return image;
    }

    /** An entry's pictures in order, without their bytes. */
    public List<LegoWoodenToyCatalogItemImage> findImages(Integer externalCatalogItemId) {
        return legoWoodenToyCatalogMapper.findImagesByItem(externalCatalogItemId);
    }

    /** The entry's picture with these bytes, without the bytes. Empty when the entry does not hold it yet. */
    public Optional<LegoWoodenToyCatalogItemImage> findImage(Integer externalCatalogItemId, String sha256) {
        return legoWoodenToyCatalogMapper.findImageByItemAndSha256(externalCatalogItemId, sha256);
    }

    /** One picture with its bytes. */
    public Optional<LegoWoodenToyCatalogItemImage> findImageWithBytes(Long imageId) {
        return legoWoodenToyCatalogMapper.findImageWithBytes(imageId);
    }

    /**
     * Removes one picture, but only if it has the given source: a capture passes
     * {@link LegoWoodenToyCatalogItemImage#SOURCE_LEGO_COM} and so can never remove a custom picture.
     * True when the picture was removed.
     */
    public boolean deleteImage(Long imageId, String imageSource) {
        return legoWoodenToyCatalogMapper.deleteImage(imageId, imageSource) == 1;
    }
}
