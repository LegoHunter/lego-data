package io.legohunter.data.dao;

import io.legohunter.data.dto.ExternalCatalogItem;
import io.legohunter.data.dto.ExternalService;
import io.legohunter.data.dto.LegoWoodenToyBricklinkCandidate;
import io.legohunter.data.dto.LegoWoodenToyBricklinkPair;
import io.legohunter.data.dto.LegoWoodenToyCatalogItem;
import io.legohunter.data.dto.LegoWoodenToyOwnedBricklinkLink;
import io.legohunter.data.mybatis.mapper.LegoWoodenToyBricklinkPairMapper;
import io.legohunter.data.mybatis.mapper.LegoWoodenToyCatalogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which BrickLink catalog item a wooden toys catalog entry is: the pairs the owner has confirmed, and a
 * number rule that suggests an item where nothing is confirmed.
 *
 * <p>The number rule: a BrickLink gear item in BrickLink's category "Toy, Early", still listed, whose number
 * equals the entry's Product Number once BrickLink's {@code .} is read as LEGO's {@code /}.
 * <ul>
 *   <li>LEGO reused Product Numbers. When several wooden entries carry the number, the BrickLink item is
 *       suggested only for an entry whose launch year is BrickLink's release year: BrickLink {@code 330} is
 *       the Ferry of 1957, not the 330 train of 1943.</li>
 *   <li>A confirmed pair wins. A BrickLink item the owner has confirmed for another entry is not suggested
 *       for this one, and a confirmed pair is not repeated as a suggestion.</li>
 * </ul>
 * A suggestion is never applied: the owner chooses.
 */
@Component
@RequiredArgsConstructor
public class LegoWoodenToyBricklinkPairDao {
    /** BrickLink's item type for gear, which holds its early wooden toys. */
    public static final String BRICKLINK_GEAR_ITEM_TYPE = "G";
    /** BrickLink's own key of its category "Toy, Early". */
    public static final String BRICKLINK_TOY_EARLY_CATEGORY_KEY = "645";
    /** Inventory state of an item that is in hand and may be listed. */
    public static final String INVENTORY_STATE_AVAILABLE = "AVAILABLE";

    private static final int BRICKLINK = ExternalService.Service.BRICKLINK.getExternalServiceId();
    private static final Pattern YEAR = Pattern.compile("(?<!\\d)(1[89]\\d{2}|20\\d{2})(?!\\d)");

    private final LegoWoodenToyBricklinkPairMapper pairMapper;
    private final LegoWoodenToyCatalogMapper legoWoodenToyCatalogMapper;

    /** Stores a pair and returns it with both sides described. The same pair cannot be stored twice. */
    public LegoWoodenToyBricklinkPair insertPair(Integer woodenToyCatalogItemId, Integer bricklinkCatalogItemId,
                                                 String note) {
        LegoWoodenToyBricklinkPair pair = LegoWoodenToyBricklinkPair.builder()
                .woodenToyCatalogItemId(woodenToyCatalogItemId)
                .bricklinkCatalogItemId(bricklinkCatalogItemId)
                .note(note)
                .build();
        pairMapper.insertPair(pair);
        return pairMapper.findPair(pair.getLegoWoodenToyBricklinkPairId()).orElse(pair);
    }

    /** True when the pair was removed. */
    public boolean deletePair(Integer pairId) {
        return pairMapper.deletePair(pairId) == 1;
    }

    public Optional<LegoWoodenToyBricklinkPair> findPair(Integer pairId) {
        return pairMapper.findPair(pairId);
    }

    public Optional<LegoWoodenToyBricklinkPair> findPair(Integer woodenToyCatalogItemId, Integer bricklinkCatalogItemId) {
        return pairMapper.findPairByItems(woodenToyCatalogItemId, bricklinkCatalogItemId);
    }

    /** The pairs of one wooden toys entry, in the order they were confirmed. */
    public List<LegoWoodenToyBricklinkPair> findPairs(Integer woodenToyCatalogItemId) {
        return pairMapper.findPairsByWoodenToy(woodenToyCatalogItemId);
    }

    /** Every pair, ordered by the wooden entry's Product Number and key. */
    public List<LegoWoodenToyBricklinkPair> findAllPairs() {
        return pairMapper.findAllPairs();
    }

    /**
     * The BrickLink items to offer for a wooden toys entry: its confirmed pairs first, then what the number
     * rule suggests. Empty when the entry is unknown or nothing is found.
     */
    public List<LegoWoodenToyBricklinkCandidate> findCandidates(Integer woodenToyCatalogItemId) {
        List<LegoWoodenToyBricklinkCandidate> candidates = new ArrayList<>();
        Set<Integer> confirmed = new HashSet<>();
        for (LegoWoodenToyBricklinkPair pair : pairMapper.findPairsByWoodenToy(woodenToyCatalogItemId)) {
            confirmed.add(pair.getBricklinkCatalogItemId());
            candidates.add(LegoWoodenToyBricklinkCandidate.builder()
                    .source(LegoWoodenToyBricklinkCandidate.SOURCE_CONFIRMED)
                    .bricklinkCatalogItemId(pair.getBricklinkCatalogItemId())
                    .bricklinkItemNumber(pair.getBricklinkItemNumber())
                    .bricklinkItemTypeCode(pair.getBricklinkItemTypeCode())
                    .bricklinkItemName(pair.getBricklinkItemName())
                    .bricklinkItemUrl(pair.getBricklinkItemUrl())
                    .bricklinkYearReleased(pair.getBricklinkYearReleased())
                    .noLongerListed(pair.getBricklinkNoLongerListed())
                    .legoWoodenToyBricklinkPairId(pair.getLegoWoodenToyBricklinkPairId())
                    .note(pair.getNote())
                    .build());
        }
        candidates.addAll(findNumberRuleSuggestions(woodenToyCatalogItemId, confirmed));
        return candidates;
    }

    /** What the number rule alone suggests for an entry, leaving out the BrickLink items given. */
    private List<LegoWoodenToyBricklinkCandidate> findNumberRuleSuggestions(Integer woodenToyCatalogItemId,
                                                                           Set<Integer> alreadyOffered) {
        Optional<LegoWoodenToyCatalogItem> entry = legoWoodenToyCatalogMapper.findItem(woodenToyCatalogItemId);
        if (entry.isEmpty() || entry.get().getProductNumber() == null || entry.get().getProductNumber().isBlank()) {
            return List.of();
        }
        String productNumber = entry.get().getProductNumber().trim();
        List<ExternalCatalogItem> matches = pairMapper.findNumberRuleMatches(BRICKLINK, BRICKLINK_GEAR_ITEM_TYPE,
                BRICKLINK_TOY_EARLY_CATEGORY_KEY, productNumber);
        if (matches.isEmpty()) {
            return List.of();
        }
        boolean numberIsShared = legoWoodenToyCatalogMapper.findItemsByProductNumber(productNumber).size() > 1;
        Set<Integer> launchYears = years(entry.get().getLaunchYearText());
        List<LegoWoodenToyBricklinkCandidate> suggestions = new ArrayList<>();
        for (ExternalCatalogItem match : matches) {
            Integer bricklinkId = match.getExternalCatalogItemId();
            if (alreadyOffered.contains(bricklinkId)
                    || pairMapper.countPairsWithOtherWoodenToys(bricklinkId, woodenToyCatalogItemId) > 0) {
                continue;
            }
            boolean yearAgrees = match.getYearReleased() != null && launchYears.contains(match.getYearReleased());
            if (numberIsShared && !yearAgrees) {
                continue;
            }
            suggestions.add(LegoWoodenToyBricklinkCandidate.builder()
                    .source(LegoWoodenToyBricklinkCandidate.SOURCE_NUMBER_RULE)
                    .bricklinkCatalogItemId(bricklinkId)
                    .bricklinkItemNumber(match.getExternalItemKey())
                    .bricklinkItemTypeCode(match.getItemTypeCode())
                    .bricklinkItemName(match.getItemName())
                    .bricklinkItemUrl(match.getItemUrl())
                    .bricklinkYearReleased(match.getYearReleased())
                    .noLongerListed(false)
                    .yearAgrees(yearAgrees)
                    .build());
        }
        return suggestions;
    }

    /**
     * Every wooden toy that is in hand, with each of its BrickLink catalog links, or one row without a
     * BrickLink side when it has none.
     */
    public List<LegoWoodenToyOwnedBricklinkLink> findOwnedWoodenToyLinks() {
        return pairMapper.findOwnedWoodenToyLinks(BRICKLINK, INVENTORY_STATE_AVAILABLE);
    }

    /** The four-digit years in a launch year as LEGO wrote it: "1934/1936" and "1937 og 1940" hold two. */
    static Set<Integer> years(String launchYearText) {
        Set<Integer> years = new HashSet<>();
        if (launchYearText != null) {
            Matcher matcher = YEAR.matcher(launchYearText);
            while (matcher.find()) {
                years.add(Integer.valueOf(matcher.group(1)));
            }
        }
        return years;
    }
}
