package com.acgn.service.impl.search;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.UserCardVO;
import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.mapper.SearchMapper;
import com.acgn.service.search.SearchService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private static final Map<Integer, Integer> TYPE_TO_CONTENT = new HashMap<>();
    private static final Map<String, Integer> TYPE_NUM_MAP = new HashMap<>();

    private static final double K1 = 1.5;
    private static final double B = 0.75;
    private static final double W_MAIN_TITLE = 4.0;
    private static final double W_TITLE_CN = 3.5;
    private static final double W_DESC = 1.0;
    private static final double W_TAG = 3.0;
    private static final double W_CREATOR = 2.5;
    private static final double W_CATEGORY = 1.5;
    private static final double BONUS_EXACT = 10.0;
    private static final double BONUS_PREFIX = 5.0;
    private static final double BONUS_CONTAINS = 2.0;
    private static final double BONUS_TAG_HIT = 3.0;
    private static final double MIX_RELEVANCE = 0.65;
    private static final double MIX_HOT = 0.25;
    private static final double MIX_FRESH = 0.10;
    private static final int RECALL_LIMIT = 50;
    private static final int FUZZY_TRIGGER_THRESHOLD = 3;
    private static final int MAX_EDIT_DISTANCE = 2;

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT;

    static {
        TYPE_TO_CONTENT.put(1, ContentType.ANIME.getCode());
        TYPE_TO_CONTENT.put(2, ContentType.COMIC.getCode());
        TYPE_TO_CONTENT.put(3, ContentType.NOVEL.getCode());
        TYPE_TO_CONTENT.put(4, ContentType.GAME.getCode());
        TYPE_TO_CONTENT.put(5, ContentType.MUSIC.getCode());

        TYPE_NUM_MAP.put("anime", 1);
        TYPE_NUM_MAP.put("comic", 3);
        TYPE_NUM_MAP.put("novel", 4);
        TYPE_NUM_MAP.put("game", 5);
        TYPE_NUM_MAP.put("music", 6);

        PINYIN_FORMAT = new HanyuPinyinOutputFormat();
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }

    private final SearchMapper searchMapper;
    private final JdbcTemplate jdbcTemplate;
    private final RankingSnapshotMapper snapshotMapper;

    @Override
    public com.acgn.dto.search.SearchResultVO searchAll(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        if (!StringUtils.hasText(normalized.getQ())) {
            com.acgn.dto.search.SearchResultVO empty = new com.acgn.dto.search.SearchResultVO();
            empty.setQ("");
            empty.setAnimeList(Collections.emptyList());
            empty.setComicList(Collections.emptyList());
            empty.setNovelList(Collections.emptyList());
            empty.setGameList(Collections.emptyList());
            empty.setMusicList(Collections.emptyList());
            empty.setUserList(Collections.emptyList());
            return empty;
        }

        String keyword = normalized.getQ();
        String sort = defaultSort(normalized.getSort());
        String timeRange = defaultTimeRange(normalized.getTimeRange());

        com.acgn.dto.search.SearchResultVO vo = new com.acgn.dto.search.SearchResultVO();
        vo.setQ(keyword);
        vo.setTopResult(firstOrNull(searchMapper.searchContent(keyword, null, sort, timeRange, 0, 1)));
        vo.setAnimeList(fetchContentSlice(keyword, ContentType.ANIME.getCode(), sort, timeRange));
        vo.setComicList(fetchContentSlice(keyword, ContentType.COMIC.getCode(), sort, timeRange));
        vo.setNovelList(fetchContentSlice(keyword, ContentType.NOVEL.getCode(), sort, timeRange));
        vo.setGameList(fetchContentSlice(keyword, ContentType.GAME.getCode(), sort, timeRange));
        vo.setMusicList(fetchContentSlice(keyword, ContentType.MUSIC.getCode(), sort, timeRange));
        vo.setUserList(fetchUserSlice(keyword));
        return vo;
    }

    @Override
    public PageResult<ContentCardVO> searchContent(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        int page = normalized.getPage() == null ? 1 : normalized.getPage();
        int size = normalized.getSize() == null ? 20 : normalized.getSize();
        if (!StringUtils.hasText(normalized.getQ())) {
            return PageResult.empty(page, size);
        }

        Integer contentType = mapContentType(normalized.getType());
        String sort = defaultSort(normalized.getSort());
        String timeRange = defaultTimeRange(normalized.getTimeRange());
        int offset = (page - 1) * size;

        List<ContentCardVO> items = searchMapper.searchContent(normalized.getQ(), contentType, sort, timeRange, offset, size);
        Long total = searchMapper.countContent(normalized.getQ(), contentType, timeRange);
        if (items == null) {
            items = Collections.emptyList();
        }
        if (total == null) {
            total = 0L;
        }
        return new PageResult<ContentCardVO>().setTotal(total).setPage(page).setPageSize(size).setItems(items);
    }

    @Override
    public PageResult<UserCardVO> searchUser(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        int page = normalized.getPage() == null ? 1 : normalized.getPage();
        int size = normalized.getSize() == null ? 20 : normalized.getSize();
        if (!StringUtils.hasText(normalized.getQ())) {
            return PageResult.empty(page, size);
        }
        int offset = (page - 1) * size;
        List<UserCardVO> items = searchMapper.searchUsers(normalized.getQ(), offset, size);
        Long total = searchMapper.countUsers(normalized.getQ());
        if (items == null) {
            items = Collections.emptyList();
        }
        if (total == null) {
            total = 0L;
        }
        return new PageResult<UserCardVO>().setTotal(total).setPage(page).setPageSize(size).setItems(items);
    }

    @Override
    public List<String> suggestKeyword(String q) {
        if (!StringUtils.hasText(q)) {
            return Collections.emptyList();
        }
        List<String> suggestions = searchMapper.suggestKeywords(q.trim(), 10);
        return suggestions == null ? new ArrayList<>() : suggestions;
    }

    @Override
    public List<com.acgn.service.search.SearchResultVO> search(String keyword, String contentType, int page, int size) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        String kw = keyword.trim();
        String[] types = StringUtils.hasText(contentType) ? new String[] {contentType} : new String[] {"anime", "comic", "novel", "game", "music"};

        List<com.acgn.service.search.SearchResultVO> candidates = new ArrayList<>();
        for (String type : types) {
            try {
                candidates.addAll(recallByType(kw, type));
            } catch (Exception e) {
                log.error("[Search] BM25 recall failed, type={}, keyword={}", type, kw, e);
            }
        }

        if (candidates.size() < FUZZY_TRIGGER_THRESHOLD && isAllLatin(kw)) {
            mergeIntoCandidates(candidates, recallByPinyin(kw, types));
        }

        String suggestKeyword = null;
        if (candidates.size() < FUZZY_TRIGGER_THRESHOLD) {
            FuzzyResult fuzzy = recallByEditDistance(kw, types);
            suggestKeyword = fuzzy.suggestKeyword;
            mergeIntoCandidates(candidates, fuzzy.items);
        }

        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        enrichHotScore(candidates);
        double maxHot = candidates.stream().mapToDouble(c -> c.getHotScore() == null ? 0D : c.getHotScore().doubleValue()).max().orElse(1D);
        if (maxHot <= 0) {
            maxHot = 1D;
        }

        String suggest = suggestKeyword;
        for (com.acgn.service.search.SearchResultVO vo : candidates) {
            double hotNorm = (vo.getHotScore() == null ? 0D : vo.getHotScore().doubleValue()) / maxHot;
            double freshness = calcFreshness(vo.getContentId());
            double relevance = vo.getRelevanceScore() == null ? 0D : vo.getRelevanceScore();
            vo.setFinalScore(relevance * MIX_RELEVANCE + hotNorm * MIX_HOT + freshness * MIX_FRESH);
            if (Boolean.TRUE.equals(vo.getFuzzyMatched()) && StringUtils.hasText(suggest)) {
                vo.setSuggestKeyword(suggest);
            }
        }

        candidates.sort(Comparator.comparingDouble(com.acgn.service.search.SearchResultVO::getFinalScore).reversed());
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(size, 50));
        int start = (safePage - 1) * safeSize;
        if (start >= candidates.size()) {
            return Collections.emptyList();
        }
        return candidates.subList(start, Math.min(start + safeSize, candidates.size()));
    }

    @Override
    public List<String> suggest(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        String kw = keyword.trim();
        String sql = "SELECT DISTINCT title FROM content WHERE title LIKE ? AND status = 1 AND is_deleted = 0 ORDER BY update_time DESC LIMIT 10";
        List<String> byTitle = jdbcTemplate.queryForList(sql, String.class, kw + "%");
        String animeSql = "SELECT DISTINCT a.title_cn FROM anime a JOIN content c ON c.id = a.id WHERE a.title_cn LIKE ? AND c.status = 1 AND c.is_deleted = 0 ORDER BY a.update_time DESC LIMIT 5";
        List<String> byAnime = jdbcTemplate.queryForList(animeSql, String.class, kw + "%");
        LinkedHashSet<String> merged = new LinkedHashSet<>(byTitle);
        merged.addAll(byAnime);
        List<String> result = new ArrayList<>(merged);
        return result.subList(0, Math.min(10, result.size()));
    }

    private List<com.acgn.service.search.SearchResultVO> recallByType(String kw, String type) {
        switch (type) {
            case "anime":
                return recallAnime(kw);
            case "comic":
                return recallComic(kw);
            case "novel":
                return recallNovel(kw);
            case "game":
                return recallGame(kw);
            case "music":
                return recallMusic(kw);
            default:
                return Collections.emptyList();
        }
    }

    private List<com.acgn.service.search.SearchResultVO> recallAnime(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT a.id AS content_id, c.title, c.cover_url, a.title_cn, a.title_jp, a.title_en, a.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_main, "
            + "MATCH(a.title_cn,a.title_jp,a.title_en) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_anime "
            + "FROM anime a JOIN content c ON c.id = a.id WHERE c.status = 1 AND c.is_deleted = 0 "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(a.title_cn,a.title_jp,a.title_en) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ? OR a.title_cn LIKE ?) "
            + "ORDER BY (s_main*" + W_MAIN_TITLE + "+s_anime*" + W_TITLE_CN + ") DESC LIMIT " + RECALL_LIMIT;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgLen = avgLen(rows, "title_cn");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "anime");
            vo.setSubTitle((String) row.get("title_jp"));
            vo.setStatusLabel(animeStatusLabel(toInt(row.get("biz_status"))));
            vo.setTags(getTagNames(vo.getContentId(), 1));
            double relevance = W_MAIN_TITLE * bm25Tf(toDouble(row.get("s_main")), strLen(row.get("title")), avgLen)
                + W_TITLE_CN * bm25Tf(toDouble(row.get("s_anime")), strLen(row.get("title_cn")), avgLen)
                + titleBonus(kw, (String) row.get("title"))
                + titleBonus(kw, (String) row.get("title_cn"))
                + titleBonus(kw, (String) row.get("title_jp"))
                + titleBonus(kw, (String) row.get("title_en"))
                + tagMatchScore(vo.getContentId(), 1, kw);
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "title_cn", "title_jp", "title_en"));
            result.add(vo);
        }
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallComic(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT co.id AS content_id, c.title, c.cover_url, co.status AS biz_status, MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_main "
            + "FROM comic co JOIN content c ON c.id = co.id WHERE c.status = 1 AND c.is_deleted = 0 "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ?) ORDER BY s_main DESC LIMIT " + RECALL_LIMIT;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, likeKw);
        double avgLen = avgLen(rows, "title");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "comic");
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            vo.setTags(getTagNames(vo.getContentId(), 3));
            double relevance = W_MAIN_TITLE * bm25Tf(toDouble(row.get("s_main")), strLen(row.get("title")), avgLen)
                + titleBonus(kw, (String) row.get("title"))
                + tagMatchScore(vo.getContentId(), 3, kw);
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title"));
            result.add(vo);
        }
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallNovel(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT n.id AS content_id, c.title, c.cover_url, n.author, n.category, n.description, n.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(n.title,n.description) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_desc "
            + "FROM novel n JOIN content c ON c.id = n.id WHERE c.status = 1 AND n.is_deleted = 0 "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(n.title,n.description) AGAINST (? IN BOOLEAN MODE) OR n.author LIKE ? OR c.title LIKE ?) "
            + "ORDER BY (s_title*" + W_MAIN_TITLE + "+s_desc*" + W_DESC + ") DESC LIMIT " + RECALL_LIMIT;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgTitleLen = avgLen(rows, "title");
        double avgDescLen = avgLen(rows, "description");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "novel");
            vo.setSubTitle((String) row.get("author"));
            vo.setSummary(truncate((String) row.get("description"), 100));
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            vo.setTags(getTagNames(vo.getContentId(), 4));
            double relevance = W_MAIN_TITLE * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgTitleLen)
                + W_DESC * bm25Tf(toDouble(row.get("s_desc")), strLen(row.get("description")), avgDescLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("author"))
                + categoryBonus(kw, (String) row.get("category"))
                + tagMatchScore(vo.getContentId(), 4, kw);
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "author", "category", "description"));
            result.add(vo);
        }
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallGame(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT g.id AS content_id, c.title, c.cover_url, g.developer, g.descr_brief, g.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(g.descr_brief) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_desc "
            + "FROM game g JOIN content c ON c.id = g.id WHERE c.status = 1 AND g.is_deleted = 0 "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(g.descr_brief) AGAINST (? IN BOOLEAN MODE) OR g.developer LIKE ? OR c.title LIKE ?) "
            + "ORDER BY (s_title*" + W_MAIN_TITLE + "+s_desc*" + W_DESC + ") DESC LIMIT " + RECALL_LIMIT;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgTitleLen = avgLen(rows, "title");
        double avgDescLen = avgLen(rows, "descr_brief");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "game");
            vo.setSubTitle((String) row.get("developer"));
            vo.setSummary(truncate((String) row.get("descr_brief"), 100));
            vo.setStatusLabel(gameStatusLabel(toInt(row.get("biz_status"))));
            vo.setTags(getTagNames(vo.getContentId(), 5));
            double relevance = W_MAIN_TITLE * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgTitleLen)
                + W_DESC * bm25Tf(toDouble(row.get("s_desc")), strLen(row.get("descr_brief")), avgDescLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("developer"))
                + tagMatchScore(vo.getContentId(), 5, kw);
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "developer", "descr_brief"));
            result.add(vo);
        }
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallMusic(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT m.id AS content_id, c.title, c.cover_url, m.artist, m.album, m.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(m.artist,m.composer,m.lyricist,m.album) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_meta "
            + "FROM music m JOIN content c ON c.id = m.id WHERE c.status = 1 AND m.is_deleted = 0 "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(m.artist,m.composer,m.lyricist,m.album) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ? OR m.artist LIKE ?) "
            + "ORDER BY (s_title*" + W_MAIN_TITLE + "+s_meta*" + W_CREATOR + ") DESC LIMIT " + RECALL_LIMIT;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgLen = avgLen(rows, "title");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "music");
            vo.setSubTitle((String) row.get("artist"));
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            vo.setTags(getTagNames(vo.getContentId(), 6));
            double relevance = W_MAIN_TITLE * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgLen)
                + W_CREATOR * bm25Tf(toDouble(row.get("s_meta")), strLen(row.get("artist")), avgLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("artist"))
                + tagMatchScore(vo.getContentId(), 6, kw);
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "artist", "album"));
            result.add(vo);
        }
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallByPinyin(String kw, String[] types) {
        String sql = "SELECT id, title, cover_url, content_type FROM content WHERE status = 1 AND is_deleted = 0"
            + buildTypeFilterSql(types);
        List<Map<String, Object>> allTitles = jdbcTemplate.queryForList(sql);
        List<com.acgn.service.search.SearchResultVO> matched = new ArrayList<>();
        String kwLower = kw.toLowerCase();
        for (Map<String, Object> row : allTitles) {
            String title = (String) row.get("title");
            if (!StringUtils.hasText(title)) {
                continue;
            }
            String full = toFullPinyin(title);
            String initials = toInitials(title);
            boolean hit = full.contains(kwLower) || initials.equals(kwLower);
            if (!hit) {
                continue;
            }
            com.acgn.service.search.SearchResultVO vo = new com.acgn.service.search.SearchResultVO();
            Long cid = toLong(row.get("id"));
            int ctNum = toInt(row.get("content_type"));
            vo.setContentId(cid);
            vo.setContentType(ctNumToStr(ctNum));
            vo.setTitle(title);
            vo.setCoverUrl((String) row.get("cover_url"));
            vo.setFuzzyMatched(true);
            vo.setTags(getTagNames(cid, ctNum));
            double score = full.equals(kwLower) ? 8.0 : full.startsWith(kwLower) ? 6.0 : full.contains(kwLower) ? 4.0 : 3.0;
            vo.setRelevanceScore(score);
            matched.add(vo);
        }
        matched.sort(Comparator.comparingDouble(com.acgn.service.search.SearchResultVO::getRelevanceScore).reversed());
        return matched.subList(0, Math.min(RECALL_LIMIT, matched.size()));
    }

    private FuzzyResult recallByEditDistance(String kw, String[] types) {
        String sql = "SELECT id, title, cover_url, content_type FROM content WHERE status = 1 AND is_deleted = 0"
            + buildTypeFilterSql(types);
        List<Map<String, Object>> allTitles = jdbcTemplate.queryForList(sql);
        FuzzyResult result = new FuzzyResult();
        int bestDist = Integer.MAX_VALUE;
        for (Map<String, Object> row : allTitles) {
            String title = (String) row.get("title");
            if (!StringUtils.hasText(title)) {
                continue;
            }
            int dist = levenshtein(kw, title);
            if (dist > MAX_EDIT_DISTANCE) {
                continue;
            }
            com.acgn.service.search.SearchResultVO vo = new com.acgn.service.search.SearchResultVO();
            Long cid = toLong(row.get("id"));
            int ctNum = toInt(row.get("content_type"));
            vo.setContentId(cid);
            vo.setContentType(ctNumToStr(ctNum));
            vo.setTitle(title);
            vo.setCoverUrl((String) row.get("cover_url"));
            vo.setFuzzyMatched(true);
            vo.setTags(getTagNames(cid, ctNum));
            vo.setRelevanceScore((MAX_EDIT_DISTANCE + 1 - dist) * 3.0);
            result.items.add(vo);
            if (dist < bestDist) {
                bestDist = dist;
                result.suggestKeyword = title;
            }
        }
        result.items.sort(Comparator.comparingDouble(com.acgn.service.search.SearchResultVO::getRelevanceScore).reversed());
        return result;
    }

    private String buildTypeFilterSql(String[] types) {
        Set<Integer> allowedTypes = new LinkedHashSet<>();
        if (types != null) {
            for (String type : types) {
                if (!StringUtils.hasText(type)) {
                    continue;
                }
                Integer typeNum = TYPE_NUM_MAP.get(type.trim().toLowerCase());
                if (typeNum != null) {
                    allowedTypes.add(typeNum);
                }
            }
        }
        if (allowedTypes.isEmpty()) {
            return " AND 1 = 0";
        }
        if (allowedTypes.size() == 1) {
            return " AND content_type = " + allowedTypes.iterator().next();
        }
        return " AND content_type IN (" + allowedTypes.stream().map(String::valueOf).collect(Collectors.joining(",")) + ")";
    }

    private void enrichHotScore(List<com.acgn.service.search.SearchResultVO> candidates) {
        Map<String, List<com.acgn.service.search.SearchResultVO>> byType = candidates.stream().collect(Collectors.groupingBy(com.acgn.service.search.SearchResultVO::getContentType));
        for (Map.Entry<String, List<com.acgn.service.search.SearchResultVO>> entry : byType.entrySet()) {
            Long latest = snapshotMapper.selectLatestVersion(entry.getKey(), "weekly");
            if (latest == null) {
                continue;
            }
            List<RankingSnapshot> list = snapshotMapper.selectByVersion(entry.getKey(), "weekly", latest, 100);
            Map<Long, BigDecimal> hotMap = new HashMap<>();
            for (RankingSnapshot snapshot : list) {
                hotMap.put(snapshot.getContentId(), snapshot.getHotScore());
            }
            for (com.acgn.service.search.SearchResultVO vo : entry.getValue()) {
                vo.setHotScore(hotMap.getOrDefault(vo.getContentId(), BigDecimal.ZERO));
            }
        }
    }

    private double calcFreshness(Long contentId) {
        try {
            Integer days = jdbcTemplate.queryForObject("SELECT DATEDIFF(NOW(), update_time) FROM content WHERE id = ?", Integer.class, contentId);
            if (days == null || days < 0) {
                days = 0;
            }
            return 1.0 / Math.pow(days + 1, 0.3);
        } catch (Exception ignore) {
            return 0.5;
        }
    }

    private com.acgn.service.search.SearchResultVO baseVo(Map<String, Object> row, String type) {
        com.acgn.service.search.SearchResultVO vo = new com.acgn.service.search.SearchResultVO();
        vo.setContentId(toLong(row.get("content_id")));
        vo.setContentType(type);
        vo.setTitle((String) row.get("title"));
        vo.setCoverUrl((String) row.get("cover_url"));
        return vo;
    }

    private double bm25Tf(double matchScore, double docLen, double avgDocLen) {
        if (matchScore <= 0) {
            return 0;
        }
        double norm = 1 - B + B * (docLen / Math.max(avgDocLen, 1.0));
        return matchScore * (K1 + 1) / (matchScore + K1 * norm);
    }

    private double titleBonus(String kw, String title) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(title)) {
            return 0;
        }
        String k = kw.toLowerCase();
        String t = title.toLowerCase();
        if (t.equals(k)) {
            return BONUS_EXACT;
        }
        if (t.startsWith(k)) {
            return BONUS_PREFIX;
        }
        return t.contains(k) ? BONUS_CONTAINS : 0;
    }

    private double creatorBonus(String kw, String creator) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(creator)) {
            return 0;
        }
        String k = kw.toLowerCase();
        String c = creator.toLowerCase();
        if (c.equals(k)) {
            return W_CREATOR * BONUS_EXACT;
        }
        return c.contains(k) ? W_CREATOR * BONUS_CONTAINS : 0;
    }

    private double categoryBonus(String kw, String category) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(category)) {
            return 0;
        }
        return category.toLowerCase().contains(kw.toLowerCase()) ? W_CATEGORY * BONUS_CONTAINS : 0;
    }

    private double tagMatchScore(Long contentId, int ctNum, String kw) {
        String sql = "SELECT COUNT(*) FROM content_tag ct JOIN tag t ON t.id = ct.tag_id WHERE ct.content_id = ? AND ct.content_type = ? AND t.name LIKE ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, contentId, ctNum, "%" + kw + "%");
        return (count == null ? 0 : count) * BONUS_TAG_HIT * W_TAG;
    }

    private String toFullPinyin(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.toString(c).matches("[\\u4e00-\\u9fa5]")) {
                try {
                    String[] arr = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (arr != null && arr.length > 0) {
                        sb.append(arr[0]);
                    }
                } catch (BadHanyuPinyinOutputFormatCombination ignore) {
                }
            } else if (Character.isLetter(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private String toInitials(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.toString(c).matches("[\\u4e00-\\u9fa5]")) {
                try {
                    String[] arr = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (arr != null && arr.length > 0 && StringUtils.hasText(arr[0])) {
                        sb.append(arr[0].charAt(0));
                    }
                } catch (BadHanyuPinyinOutputFormatCombination ignore) {
                }
            } else if (Character.isLetter(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private boolean isAllLatin(String kw) {
        return kw.matches("[a-zA-Z]+");
    }

    private int levenshtein(String a, String b) {
        int m = a.length();
        int n = b.length();
        if (Math.abs(m - n) > MAX_EDIT_DISTANCE) {
            return MAX_EDIT_DISTANCE + 1;
        }
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= n; j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));
                }
            }
        }
        return dp[m][n];
    }

    private void mergeIntoCandidates(List<com.acgn.service.search.SearchResultVO> candidates, List<com.acgn.service.search.SearchResultVO> newItems) {
        Set<Long> exists = candidates.stream().map(com.acgn.service.search.SearchResultVO::getContentId).collect(Collectors.toSet());
        for (com.acgn.service.search.SearchResultVO item : newItems) {
            if (exists.add(item.getContentId())) {
                candidates.add(item);
            }
        }
    }

    private List<String> getTagNames(Long contentId, int ctNum) {
        String sql = "SELECT t.name FROM content_tag ct JOIN tag t ON t.id = ct.tag_id WHERE ct.content_id = ? AND ct.content_type = ?";
        return jdbcTemplate.queryForList(sql, String.class, contentId, ctNum);
    }

    private List<String> matchedFields(String kw, Map<String, Object> row, String... fields) {
        List<String> result = new ArrayList<>();
        String lower = kw.toLowerCase();
        for (String field : fields) {
            Object val = row.get(field);
            if (val instanceof String && ((String) val).toLowerCase().contains(lower)) {
                result.add(field);
            }
        }
        return result;
    }

    private double avgLen(List<Map<String, Object>> rows, String field) {
        if (rows.isEmpty()) {
            return 10;
        }
        return rows.stream().mapToDouble(r -> strLen(r.get(field))).average().orElse(10);
    }

    private String truncate(String s, int max) {
        if (!StringUtils.hasText(s) || s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "…";
    }

    private double strLen(Object v) {
        return v == null ? 0 : ((String) v).length();
    }

    private String ctNumToStr(int ctNum) {
        switch (ctNum) {
            case 1:
                return "anime";
            case 3:
                return "comic";
            case 4:
                return "novel";
            case 5:
                return "game";
            case 6:
                return "music";
            default:
                return "anime";
        }
    }

    private String animeStatusLabel(int s) {
        switch (s) {
            case 1:
                return "连载中";
            case 2:
                return "完结";
            default:
                return "未上线";
        }
    }

    private String commonStatusLabel(int s) {
        return s == 1 ? "已上线" : "未上线";
    }

    private String gameStatusLabel(int s) {
        switch (s) {
            case 1:
                return "已上线";
            case 2:
                return "即将上线";
            default:
                return "未上线";
        }
    }

    private Long toLong(Object v) {
        return v == null ? 0L : ((Number) v).longValue();
    }

    private int toInt(Object v) {
        return v == null ? 0 : ((Number) v).intValue();
    }

    private double toDouble(Object v) {
        return v == null ? 0D : (v instanceof BigDecimal ? ((BigDecimal) v).doubleValue() : ((Number) v).doubleValue());
    }

    private List<ContentCardVO> fetchContentSlice(String keyword, Integer contentType, String sort, String timeRange) {
        List<ContentCardVO> list = searchMapper.searchContent(keyword, contentType, sort, timeRange, 0, 6);
        return list == null ? Collections.emptyList() : list;
    }

    private List<UserCardVO> fetchUserSlice(String keyword) {
        List<UserCardVO> list = searchMapper.searchUsers(keyword, 0, 6);
        return list == null ? Collections.emptyList() : list;
    }

    private SearchRequest normalize(SearchRequest req) {
        SearchRequest normalized = req == null ? new SearchRequest() : req;
        if (StringUtils.hasText(normalized.getQ())) {
            normalized.setQ(normalized.getQ().trim());
        }
        if (normalized.getPage() == null || normalized.getPage() < 1) {
            normalized.setPage(1);
        }
        if (normalized.getSize() == null || normalized.getSize() < 1) {
            normalized.setSize(20);
        } else if (normalized.getSize() > 100) {
            normalized.setSize(100);
        }
        return normalized;
    }

    private Integer mapContentType(Integer type) {
        if (type == null || type == 0) {
            return null;
        }
        return TYPE_TO_CONTENT.get(type);
    }

    private String defaultSort(String sort) {
        return StringUtils.hasText(sort) ? sort : "relevance";
    }

    private String defaultTimeRange(String timeRange) {
        return StringUtils.hasText(timeRange) ? timeRange : "all";
    }

    private ContentCardVO firstOrNull(List<ContentCardVO> list) {
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    private static class FuzzyResult {
        private final List<com.acgn.service.search.SearchResultVO> items = new ArrayList<>();
        private String suggestKeyword;
    }
}
