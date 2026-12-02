package io.legohunter.data.dao;

import io.legohunter.data.dto.ItemInventoryExternalCatalogItem;
import io.legohunter.data.mybatis.mapper.ItemInventoryExternalCatalogItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The links between an owned item and the catalog items that identify it.
 *
 * <p>The rule kept here: an item that has links has exactly one primary link, and it may belong to
 * any catalog. The other links are secondary. Every write is checked against the item's current links
 * and refused with a {@link CatalogLinkRuleException} when it would leave the item with two primary
 * links or with none. The database keeps the first half of the rule on its own, with a unique key that
 * allows one primary link per item; that is the backstop when two writers race.
 *
 * <p>To add a link without deciding its role, use {@link #link}. To change which link is primary, use
 * {@link #makePrimary}.
 */
@Component
@RequiredArgsConstructor
public class ItemInventoryExternalCatalogItemDao {
    private final ItemInventoryExternalCatalogItemMapper itemInventoryExternalCatalogItemMapper;

    public Set<ItemInventoryExternalCatalogItem> findAll() {
        return itemInventoryExternalCatalogItemMapper.findAll();
    }

    public Optional<ItemInventoryExternalCatalogItem> findByItemInventoryIdAndExternalCatalogItemId(Integer itemInventoryId, Integer externalCatalogItemId) {
        return itemInventoryExternalCatalogItemMapper.findByItemInventoryIdAndExternalCatalogItemId(itemInventoryId, externalCatalogItemId);
    }

    public Set<ItemInventoryExternalCatalogItem> findByItemInventoryId(Integer itemInventoryId) {
        return itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId);
    }

    public Set<ItemInventoryExternalCatalogItem> findByExternalCatalogItemId(Integer externalCatalogItemId) {
        return itemInventoryExternalCatalogItemMapper.findByExternalCatalogItemId(externalCatalogItemId);
    }

    /** The item's primary link, or empty when the item has no links. */
    public Optional<ItemInventoryExternalCatalogItem> findPrimaryByItemInventoryId(Integer itemInventoryId) {
        return primaryOf(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId));
    }

    /**
     * Adds a link in the role it states. A primary link is refused when the item already has one; a
     * secondary link is refused when the item has no primary link yet.
     */
    @Transactional
    public ItemInventoryExternalCatalogItem insert(ItemInventoryExternalCatalogItem link) {
        checkRole(link);
        itemInventoryExternalCatalogItemMapper.insert(link);
        return reload(link);
    }

    /**
     * Rewrites an existing link. The role may be restated but not changed here: use
     * {@link #makePrimary} to move the primary role to another link.
     */
    @Transactional
    public ItemInventoryExternalCatalogItem update(ItemInventoryExternalCatalogItem link) {
        checkRole(link);
        itemInventoryExternalCatalogItemMapper.update(link);
        return reload(link);
    }

    /** {@link #insert} when the link is new, {@link #update} when it exists. The same rules apply. */
    @Transactional
    public ItemInventoryExternalCatalogItem upsert(ItemInventoryExternalCatalogItem link) {
        boolean exists = itemInventoryExternalCatalogItemMapper
                .findByItemInventoryIdAndExternalCatalogItemId(link.getItemInventoryId(), link.getExternalCatalogItemId())
                .isPresent();
        return exists ? update(link) : insert(link);
    }

    /**
     * Makes sure the item is linked to the catalog item, and leaves an existing link as it is. A new
     * link becomes the primary one when the item has none, and a secondary one otherwise.
     */
    @Transactional
    public ItemInventoryExternalCatalogItem link(Integer itemInventoryId, Integer externalCatalogItemId) {
        itemInventoryExternalCatalogItemMapper.lockItem(itemInventoryId);
        Set<ItemInventoryExternalCatalogItem> links = itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId);
        Optional<ItemInventoryExternalCatalogItem> existing = links.stream()
                .filter(link -> Objects.equals(link.getExternalCatalogItemId(), externalCatalogItemId))
                .findFirst();
        if (existing.isPresent()) {
            return existing.get();
        }
        ItemInventoryExternalCatalogItem link = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(itemInventoryId)
                .externalCatalogItemId(externalCatalogItemId)
                .primary(primaryOf(links).isEmpty())
                .build();
        itemInventoryExternalCatalogItemMapper.insert(link);
        return reload(link);
    }

    /**
     * Moves the primary role to another of the item's existing links. The link that was primary
     * becomes secondary. Nothing changes when the link is already primary.
     */
    @Transactional
    public ItemInventoryExternalCatalogItem makePrimary(Integer itemInventoryId, Integer externalCatalogItemId) {
        itemInventoryExternalCatalogItemMapper.lockItem(itemInventoryId);
        ItemInventoryExternalCatalogItem link = itemInventoryExternalCatalogItemMapper
                .findByItemInventoryIdAndExternalCatalogItemId(itemInventoryId, externalCatalogItemId)
                .orElseThrow(() -> new CatalogLinkRuleException(
                        "Item %d has no link to catalog item %d, so that link cannot be made primary"
                                .formatted(itemInventoryId, externalCatalogItemId)));
        if (Boolean.TRUE.equals(link.getPrimary())) {
            return link;
        }
        itemInventoryExternalCatalogItemMapper.clearPrimary(itemInventoryId);
        itemInventoryExternalCatalogItemMapper.setPrimary(itemInventoryId, externalCatalogItemId);
        return reload(link);
    }

    /**
     * Moves a secondary link of an item to another catalog item, in one step. For the case where a service
     * renumbered an item: the link to the old catalog item goes, a secondary link to the new one comes.
     *
     * <p>Refused when the item has no link to the old catalog item, when that link is the primary one (the
     * primary link says what the item is; change it with {@link #makePrimary}), or when the item is already
     * linked to the new catalog item.
     */
    @Transactional
    public ItemInventoryExternalCatalogItem replaceSecondary(Integer itemInventoryId,
                                                             Integer fromExternalCatalogItemId,
                                                             Integer toExternalCatalogItemId) {
        itemInventoryExternalCatalogItemMapper.lockItem(itemInventoryId);
        Set<ItemInventoryExternalCatalogItem> links = itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId);
        ItemInventoryExternalCatalogItem from = links.stream()
                .filter(link -> Objects.equals(link.getExternalCatalogItemId(), fromExternalCatalogItemId))
                .findFirst()
                .orElseThrow(() -> new CatalogLinkRuleException(
                        "Item %d has no link to catalog item %d, so that link cannot be replaced"
                                .formatted(itemInventoryId, fromExternalCatalogItemId)));
        if (Boolean.TRUE.equals(from.getPrimary())) {
            throw new CatalogLinkRuleException(
                    "Catalog item %d is the primary link of item %d; only a secondary link can be replaced"
                            .formatted(fromExternalCatalogItemId, itemInventoryId));
        }
        if (links.stream().anyMatch(link -> Objects.equals(link.getExternalCatalogItemId(), toExternalCatalogItemId))) {
            throw new CatalogLinkRuleException(
                    "Item %d is already linked to catalog item %d"
                            .formatted(itemInventoryId, toExternalCatalogItemId));
        }
        itemInventoryExternalCatalogItemMapper.delete(itemInventoryId, fromExternalCatalogItemId);
        ItemInventoryExternalCatalogItem to = ItemInventoryExternalCatalogItem.builder()
                .itemInventoryId(itemInventoryId)
                .externalCatalogItemId(toExternalCatalogItemId)
                .primary(false)
                .build();
        itemInventoryExternalCatalogItemMapper.insert(to);
        return reload(to);
    }

    /**
     * Removes a link. The primary link is refused while the item has other links: make another link
     * primary first. An item's last link can be removed.
     */
    @Transactional
    public void delete(Integer itemInventoryId, Integer externalCatalogItemId) {
        Set<ItemInventoryExternalCatalogItem> links = itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId);
        boolean removesPrimary = primaryOf(links)
                .filter(primary -> Objects.equals(primary.getExternalCatalogItemId(), externalCatalogItemId))
                .isPresent();
        if (removesPrimary && links.size() > 1) {
            throw new CatalogLinkRuleException(
                    "Catalog item %d is the primary link of item %d, which has other links; make another link primary first"
                            .formatted(externalCatalogItemId, itemInventoryId));
        }
        itemInventoryExternalCatalogItemMapper.delete(itemInventoryId, externalCatalogItemId);
    }

    private void checkRole(ItemInventoryExternalCatalogItem link) {
        Integer itemInventoryId = link.getItemInventoryId();
        Integer externalCatalogItemId = link.getExternalCatalogItemId();
        Optional<ItemInventoryExternalCatalogItem> otherPrimary =
                primaryOf(itemInventoryExternalCatalogItemMapper.findByItemInventoryId(itemInventoryId))
                        .filter(primary -> !Objects.equals(primary.getExternalCatalogItemId(), externalCatalogItemId));
        if (Boolean.TRUE.equals(link.getPrimary())) {
            if (otherPrimary.isPresent()) {
                throw new CatalogLinkRuleException(
                        "Item %d already has a primary link, to catalog item %d; the link to catalog item %d cannot be primary as well"
                                .formatted(itemInventoryId, otherPrimary.get().getExternalCatalogItemId(), externalCatalogItemId));
            }
        } else if (otherPrimary.isEmpty()) {
            throw new CatalogLinkRuleException(
                    "The link of item %d to catalog item %d cannot be secondary: the item would have no primary link"
                            .formatted(itemInventoryId, externalCatalogItemId));
        }
    }

    private static Optional<ItemInventoryExternalCatalogItem> primaryOf(Set<ItemInventoryExternalCatalogItem> links) {
        return links.stream()
                .filter(link -> Boolean.TRUE.equals(link.getPrimary()))
                .findFirst();
    }

    private ItemInventoryExternalCatalogItem reload(ItemInventoryExternalCatalogItem link) {
        return itemInventoryExternalCatalogItemMapper
                .findByItemInventoryIdAndExternalCatalogItemId(link.getItemInventoryId(), link.getExternalCatalogItemId())
                .orElseThrow();
    }
}
