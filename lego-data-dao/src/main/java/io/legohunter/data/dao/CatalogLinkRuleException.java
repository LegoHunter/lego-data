package io.legohunter.data.dao;

/**
 * A write to an item's catalog links was refused because it would break the rule that an item has
 * exactly one primary catalog link. Nothing was written.
 */
public class CatalogLinkRuleException extends IllegalStateException {
    public CatalogLinkRuleException(String message) {
        super(message);
    }
}
