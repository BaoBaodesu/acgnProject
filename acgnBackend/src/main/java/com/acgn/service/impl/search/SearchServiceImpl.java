package com.acgn.service.impl.search;

import com.acgn.common.ContentType;
import com.acgn.common.ContentTypeMappings;
import com.acgn.config.SearchRankingProperties;
import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.UserCardVO;
import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.mapper.SearchMapper;
import com.acgn.service.search.SearchService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT;
    private static final String MATCH_MODE_TITLE = "TITLE";
    private static final String MATCH_MODE_EXPANDED = "EXPANDED";
    private static final int MIN_EDIT_DISTANCE_KEYWORD_LENGTH = 3;

    static {
        PINYIN_FORMAT = new HanyuPinyinOutputFormat();
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }

    private final SearchMapper searchMapper;
    private final JdbcTemplate jdbcTemplate;
    private final RankingSnapshotMapper snapshotMapper;
    private final SearchRankingProperties rankingProperties;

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
        KeywordProfile keywordProfile = analyzeKeyword(keyword);
        String sort = defaultSort(normalized.getSort());
        String timeRange = defaultTimeRange(normalized.getTimeRange());

        com.acgn.dto.search.SearchResultVO vo = new com.acgn.dto.search.SearchResultVO();
        vo.setQ(keyword);
        vo.setTopResult(firstOrNull(fetchContentSlice(keyword, null, sort, timeRange, 0, 1, keywordProfile)));
        vo.setAnimeList(fetchContentSlice(keyword, ContentType.ANIME.getCode(), sort, timeRange, 0, 6, keywordProfile));
        vo.setComicList(fetchContentSlice(keyword, ContentType.COMIC.getCode(), sort, timeRange, 0, 6, keywordProfile));
        vo.setNovelList(fetchContentSlice(keyword, ContentType.NOVEL.getCode(), sort, timeRange, 0, 6, keywordProfile));
        vo.setGameList(fetchContentSlice(keyword, ContentType.GAME.getCode(), sort, timeRange, 0, 6, keywordProfile));
        vo.setMusicList(fetchContentSlice(keyword, ContentType.MUSIC.getCode(), sort, timeRange, 0, 6, keywordProfile));
        vo.setUserList(fetchUserSlice(keyword));
        fillEmptySlicesByRecall(vo, keyword);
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
        KeywordProfile keywordProfile = analyzeKeyword(normalized.getQ());

        ContentPageResult titleResult = queryContentPage(normalized.getQ(), contentType, sort, timeRange, offset, size, keywordProfile, true);
        if (titleResult.total > 0) {
            return new PageResult<ContentCardVO>()
                .setTotal(titleResult.total)
                .setPage(page)
                .setPageSize(size)
                .setItems(titleResult.items);
        }

        ContentPageResult expandedResult = queryContentPage(normalized.getQ(), contentType, sort, timeRange, offset, size, keywordProfile, false);
        return new PageResult<ContentCardVO>()
            .setTotal(expandedResult.total)
            .setPage(page)
            .setPageSize(size)
            .setItems(expandedResult.items);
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
        KeywordProfile keywordProfile = analyzeKeyword(kw);

        List<com.acgn.service.search.SearchResultVO> candidates = new ArrayList<>();
        for (String type : types) {
            try {
                candidates.addAll(recallByType(kw, type));
            } catch (Exception e) {
                log.error("[Search] BM25 recall failed, type={}, keyword={}", type, kw, e);
            }
        }

        if (candidates.size() < rankingProperties.getRecall().getFuzzyTriggerThreshold() && keywordProfile.hasLatin()) {
            mergeIntoCandidates(candidates, recallByPinyin(keywordProfile.getPinyinKeyword(), types));
        }

        String suggestKeyword = null;
        if (candidates.size() < rankingProperties.getRecall().getFuzzyTriggerThreshold() && shouldUseEditDistanceFuzzy(kw)) {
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
        Map<Long, Double> freshnessMap = batchCalcFreshness(candidates);
        for (com.acgn.service.search.SearchResultVO vo : candidates) {
            double hotNorm = (vo.getHotScore() == null ? 0D : vo.getHotScore().doubleValue()) / maxHot;
            double freshness = freshnessMap.getOrDefault(vo.getContentId(), 0.0);
            double relevance = vo.getRelevanceScore() == null ? 0D : vo.getRelevanceScore();
            double mixRelevance = rankingProperties.getMix().getRelevance();
            double mixHot = rankingProperties.getMix().getHot();
            double mixFresh = rankingProperties.getMix().getFresh();
            vo.setFinalScore(relevance * mixRelevance + hotNorm * mixHot + freshness * mixFresh);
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
        String sql = "SELECT DISTINCT title FROM content WHERE title LIKE ? AND status IN (1, 2) AND is_deleted = 0 ORDER BY update_time DESC LIMIT 10";
        List<String> byTitle = jdbcTemplate.queryForList(sql, String.class, kw + "%");
        String animeSql = "SELECT DISTINCT a.title_cn FROM anime a JOIN content c ON c.id = a.id WHERE a.title_cn LIKE ? AND c.status IN (1, 2) AND c.is_deleted = 0 ORDER BY a.update_time DESC LIMIT 5";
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
            + "FROM anime a JOIN content c ON c.id = a.id WHERE c.status IN (1, 2) AND c.is_deleted = 0 AND a.status IN (1, 2) "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(a.title_cn,a.title_jp,a.title_en) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ? OR a.title_cn LIKE ?) "
            + "ORDER BY (s_main*" + rankingProperties.getWeights().getMainTitle() + "+s_anime*" + rankingProperties.getWeights().getTitleCn() + ") DESC LIMIT "
            + rankingProperties.getRecall().getRecallLimit();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgLen = avgLen(rows, "title_cn");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "anime");
            vo.setSubTitle((String) row.get("title_jp"));
            vo.setStatusLabel(animeStatusLabel(toInt(row.get("biz_status"))));
            double relevance = rankingProperties.getWeights().getMainTitle() * bm25Tf(toDouble(row.get("s_main")), strLen(row.get("title")), avgLen)
                + rankingProperties.getWeights().getTitleCn() * bm25Tf(toDouble(row.get("s_anime")), strLen(row.get("title_cn")), avgLen)
                + titleBonus(kw, (String) row.get("title"))
                + titleBonus(kw, (String) row.get("title_cn"))
                + titleBonus(kw, (String) row.get("title_jp"))
                + titleBonus(kw, (String) row.get("title_en"));
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "title_cn", "title_jp", "title_en"));
            result.add(vo);
        }
        enrichTagsAndScores(result, ContentType.ANIME.getCode(), kw);
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallComic(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT co.id AS content_id, c.title, c.cover_url, co.status AS biz_status, MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_main "
            + "FROM comic co JOIN content c ON c.id = co.id WHERE c.status IN (1, 2) AND c.is_deleted = 0 AND co.status IN (1, 2) "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ?) ORDER BY s_main DESC LIMIT "
            + rankingProperties.getRecall().getRecallLimit();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, likeKw);
        double avgLen = avgLen(rows, "title");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "comic");
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            double relevance = rankingProperties.getWeights().getMainTitle()
                * bm25Tf(toDouble(row.get("s_main")), strLen(row.get("title")), avgLen)
                + titleBonus(kw, (String) row.get("title"));
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title"));
            result.add(vo);
        }
        enrichTagsAndScores(result, ContentType.COMIC.getCode(), kw);
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallNovel(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT n.id AS content_id, c.title, c.cover_url, n.author, n.category, n.description, n.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(n.title,n.description) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_desc "
            + "FROM novel n JOIN content c ON c.id = n.id WHERE c.status IN (1, 2) AND n.is_deleted = 0 AND n.status IN (1, 2) "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(n.title,n.description) AGAINST (? IN BOOLEAN MODE) OR n.author LIKE ? OR c.title LIKE ?) "
            + "ORDER BY (s_title*" + rankingProperties.getWeights().getMainTitle() + "+s_desc*" + rankingProperties.getWeights().getDesc() + ") DESC LIMIT "
            + rankingProperties.getRecall().getRecallLimit();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgTitleLen = avgLen(rows, "title");
        double avgDescLen = avgLen(rows, "description");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "novel");
            vo.setSubTitle((String) row.get("author"));
            vo.setSummary(truncate((String) row.get("description"), 100));
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            double relevance = rankingProperties.getWeights().getMainTitle()
                * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgTitleLen)
                + rankingProperties.getWeights().getDesc()
                * bm25Tf(toDouble(row.get("s_desc")), strLen(row.get("description")), avgDescLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("author"))
                + categoryBonus(kw, (String) row.get("category"));
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "author", "category", "description"));
            result.add(vo);
        }
        enrichTagsAndScores(result, ContentType.NOVEL.getCode(), kw);
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallGame(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT g.id AS content_id, c.title, c.cover_url, g.developer, g.descr_brief, g.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(g.descr_brief) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_desc "
            + "FROM game g JOIN content c ON c.id = g.id WHERE c.status IN (1, 2) AND g.is_deleted = 0 AND g.status IN (1, 2) "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(g.descr_brief) AGAINST (? IN BOOLEAN MODE) OR g.developer LIKE ? OR c.title LIKE ?) "
            + "ORDER BY (s_title*" + rankingProperties.getWeights().getMainTitle() + "+s_desc*" + rankingProperties.getWeights().getDesc() + ") DESC LIMIT "
            + rankingProperties.getRecall().getRecallLimit();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgTitleLen = avgLen(rows, "title");
        double avgDescLen = avgLen(rows, "descr_brief");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "game");
            vo.setSubTitle((String) row.get("developer"));
            vo.setSummary(truncate((String) row.get("descr_brief"), 100));
            vo.setStatusLabel(gameStatusLabel(toInt(row.get("biz_status"))));
            double relevance = rankingProperties.getWeights().getMainTitle()
                * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgTitleLen)
                + rankingProperties.getWeights().getDesc()
                * bm25Tf(toDouble(row.get("s_desc")), strLen(row.get("descr_brief")), avgDescLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("developer"));
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "developer", "descr_brief"));
            result.add(vo);
        }
        enrichTagsAndScores(result, ContentType.GAME.getCode(), kw);
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallMusic(String kw) {
        String likeKw = "%" + kw + "%";
        String sql = "SELECT m.id AS content_id, c.title, c.cover_url, m.artist, m.album, m.status AS biz_status, "
            + "MATCH(c.title) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_title, MATCH(m.artist,m.composer,m.lyricist,m.album) AGAINST (? IN NATURAL LANGUAGE MODE) AS s_meta "
            + "FROM music m JOIN content c ON c.id = m.id WHERE c.status IN (1, 2) AND m.is_deleted = 0 AND m.status IN (1, 2) "
            + "AND (MATCH(c.title) AGAINST (? IN BOOLEAN MODE) OR MATCH(m.artist,m.composer,m.lyricist,m.album) AGAINST (? IN BOOLEAN MODE) OR c.title LIKE ? OR m.artist LIKE ?) "
            + "ORDER BY (s_title*" + rankingProperties.getWeights().getMainTitle() + "+s_meta*" + rankingProperties.getWeights().getCreator() + ") DESC LIMIT "
            + rankingProperties.getRecall().getRecallLimit();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, kw, kw, kw, kw, likeKw, likeKw);
        double avgLen = avgLen(rows, "title");
        List<com.acgn.service.search.SearchResultVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            com.acgn.service.search.SearchResultVO vo = baseVo(row, "music");
            vo.setSubTitle((String) row.get("artist"));
            vo.setStatusLabel(commonStatusLabel(toInt(row.get("biz_status"))));
            double relevance = rankingProperties.getWeights().getMainTitle()
                * bm25Tf(toDouble(row.get("s_title")), strLen(row.get("title")), avgLen)
                + rankingProperties.getWeights().getCreator()
                * bm25Tf(toDouble(row.get("s_meta")), strLen(row.get("artist")), avgLen)
                + titleBonus(kw, (String) row.get("title"))
                + creatorBonus(kw, (String) row.get("artist"));
            vo.setRelevanceScore(relevance);
            vo.setMatchedFields(matchedFields(kw, row, "title", "artist", "album"));
            result.add(vo);
        }
        enrichTagsAndScores(result, ContentType.MUSIC.getCode(), kw);
        return result;
    }

    private List<com.acgn.service.search.SearchResultVO> recallByPinyin(String kw, String[] types) {
        String normalizedKw = normalizePinyinKeyword(kw);
        if (!StringUtils.hasText(normalizedKw)) {
            return Collections.emptyList();
        }
        int maxLen = rankingProperties.getRecall().getMaxEditKeywordLength();
        if (normalizedKw.length() > maxLen) {
            return Collections.emptyList();
        }
        int maxCandidates = rankingProperties.getRecall().getFuzzyMaxCandidates();
        String sql = "SELECT id, title, cover_url, content_type FROM content WHERE status IN (1, 2) AND is_deleted = 0"
            + buildTypeFilterSql(types)
            + " ORDER BY update_time DESC LIMIT " + maxCandidates;
        List<Map<String, Object>> allTitles = jdbcTemplate.queryForList(sql);
        List<com.acgn.service.search.SearchResultVO> matched = new ArrayList<>();
        for (Map<String, Object> row : allTitles) {
            String title = (String) row.get("title");
            if (!StringUtils.hasText(title)) {
                continue;
            }
            String full = toFullPinyin(title);
            String initials = toInitials(title);
            boolean hit = full.contains(normalizedKw)
                || initials.equals(normalizedKw)
                || initials.startsWith(normalizedKw);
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
            double score = full.equals(normalizedKw) ? 8.0 : full.startsWith(normalizedKw) ? 6.0 : full.contains(normalizedKw) ? 4.0 : 3.0;
            vo.setRelevanceScore(score);
            matched.add(vo);
        }
        matched.sort(Comparator.comparingDouble(com.acgn.service.search.SearchResultVO::getRelevanceScore).reversed());
        int limit = rankingProperties.getRecall().getRecallLimit();
        return matched.subList(0, Math.min(limit, matched.size()));
    }

    private FuzzyResult recallByEditDistance(String kw, String[] types) {
        int maxLen = rankingProperties.getRecall().getMaxEditKeywordLength();
        if (kw.length() > maxLen) {
            return new FuzzyResult();
        }
        int maxCandidates = rankingProperties.getRecall().getFuzzyMaxCandidates();
        int maxEditDistance = rankingProperties.getRecall().getMaxEditDistance();
        int keywordLen = kw.length();
        int minTitleLen = Math.max(1, keywordLen - maxEditDistance);
        int maxTitleLen = keywordLen + maxEditDistance;
        String sql = "SELECT id, title, cover_url, content_type FROM content WHERE status IN (1, 2) AND is_deleted = 0"
            + buildTypeFilterSql(types)
            + " AND CHAR_LENGTH(title) BETWEEN ? AND ?"
            + " ORDER BY update_time DESC LIMIT " + maxCandidates;
        List<Map<String, Object>> allTitles = jdbcTemplate.queryForList(sql, minTitleLen, maxTitleLen);
        FuzzyResult result = new FuzzyResult();
        int bestDist = Integer.MAX_VALUE;
        String kwLower = kw.toLowerCase();
        for (Map<String, Object> row : allTitles) {
            String title = (String) row.get("title");
            if (!StringUtils.hasText(title)) {
                continue;
            }
            int dist = levenshtein(kwLower, title.toLowerCase());
            if (dist > rankingProperties.getRecall().getMaxEditDistance()) {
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
            vo.setRelevanceScore((rankingProperties.getRecall().getMaxEditDistance() + 1 - dist) * 3.0);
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
                Integer typeCode = ContentTypeMappings.keyToContentCode(type);
                if (typeCode != null) {
                    allowedTypes.add(typeCode);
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

    /**
     * 批量计算候选内容的新鲜度，避免在排序阶段对每条记录单独查询。
     */
    private Map<Long, Double> batchCalcFreshness(List<com.acgn.service.search.SearchResultVO> candidates) {
        Map<Long, Double> result = new HashMap<>();
        if (candidates == null || candidates.isEmpty()) {
            return result;
        }
        List<Long> ids = candidates.stream()
            .map(com.acgn.service.search.SearchResultVO::getContentId)
            .filter(id -> id != null && id > 0)
            .distinct()
            .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return result;
        }
        try {
            String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
            String sql = "SELECT id, DATEDIFF(NOW(), update_time) AS days FROM content WHERE id IN (" + placeholders + ")";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, ids.toArray());
            for (Map<String, Object> row : rows) {
                Long id = toLong(row.get("id"));
                Object daysVal = row.get("days");
                int days = daysVal == null ? 0 : ((Number) daysVal).intValue();
                if (days < 0) {
                    days = 0;
                }
                double freshness = 1.0 / Math.pow(days + 1, 0.3);
                result.put(id, freshness);
            }
        } catch (Exception e) {
            log.warn("[Search] batchCalcFreshness failed, fallback to default freshness. size={}", candidates.size(), e);
        }
        // 对未命中的内容使用一个温和的默认值，保持排序稳定
        for (com.acgn.service.search.SearchResultVO vo : candidates) {
            Long id = vo.getContentId();
            if (id != null && !result.containsKey(id)) {
                result.put(id, 0.5);
            }
        }
        return result;
    }

    /**
     * 批量加载标签名称并按关键词命中次数计算标签相关加分，避免对每条记录重复查询。
     */
    private void enrichTagsAndScores(List<com.acgn.service.search.SearchResultVO> items, int ctNum, String kw) {
        if (items == null || items.isEmpty()) {
            return;
        }
        List<Long> ids = items.stream()
            .map(com.acgn.service.search.SearchResultVO::getContentId)
            .filter(id -> id != null && id > 0)
            .distinct()
            .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));

        // 查询所有标签名称，使用 GROUP_CONCAT 减少往返次数
        String tagSql = "SELECT ct.content_id, GROUP_CONCAT(t.name ORDER BY t.name SEPARATOR ',') AS names "
            + "FROM content_tag ct JOIN tag t ON t.id = ct.tag_id "
            + "WHERE ct.content_type = ? AND ct.content_id IN (" + placeholders + ") "
            + "GROUP BY ct.content_id";
        List<Object> tagParams = new ArrayList<>();
        tagParams.add(ctNum);
        tagParams.addAll(ids);
        List<Map<String, Object>> tagRows = jdbcTemplate.queryForList(tagSql, tagParams.toArray());
        Map<Long, List<String>> tagNameMap = new HashMap<>();
        for (Map<String, Object> row : tagRows) {
            Long id = toLong(row.get("content_id"));
            Object namesObj = row.get("names");
            if (namesObj instanceof String) {
                String names = (String) namesObj;
                if (StringUtils.hasText(names)) {
                    tagNameMap.put(id, Arrays.asList(names.split(",")));
                }
            }
        }

        // 如果有关键词，则再查一次命中次数用于加分
        Map<Long, Integer> hitCountMap = new HashMap<>();
        if (StringUtils.hasText(kw)) {
            String hitSql = "SELECT ct.content_id, COUNT(*) AS hits "
                + "FROM content_tag ct JOIN tag t ON t.id = ct.tag_id "
                + "WHERE ct.content_type = ? AND ct.content_id IN (" + placeholders + ") AND t.name LIKE ? "
                + "GROUP BY ct.content_id";
            List<Object> hitParams = new ArrayList<>();
            hitParams.add(ctNum);
            hitParams.addAll(ids);
            hitParams.add("%" + kw + "%");
            List<Map<String, Object>> hitRows = jdbcTemplate.queryForList(hitSql, hitParams.toArray());
            for (Map<String, Object> row : hitRows) {
                Long id = toLong(row.get("content_id"));
                Object hitsVal = row.get("hits");
                int hits = hitsVal == null ? 0 : ((Number) hitsVal).intValue();
                hitCountMap.put(id, hits);
            }
        }

        double bonusTagHit = rankingProperties.getWeights().getBonusTagHit();
        double wTag = rankingProperties.getWeights().getTag();
        for (com.acgn.service.search.SearchResultVO vo : items) {
            Long id = vo.getContentId();
            if (id == null || id <= 0) {
                continue;
            }
            List<String> tags = tagNameMap.get(id);
            if (tags != null) {
                vo.setTags(tags);
            }
            if (!hitCountMap.isEmpty()) {
                int hits = hitCountMap.getOrDefault(id, 0);
                if (hits > 0) {
                    double base = vo.getRelevanceScore() == null ? 0D : vo.getRelevanceScore();
                    vo.setRelevanceScore(base + hits * bonusTagHit * wTag);
                }
            }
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
        double k1 = rankingProperties.getBm25().getK1();
        double b = rankingProperties.getBm25().getB();
        double norm = 1 - b + b * (docLen / Math.max(avgDocLen, 1.0));
        return matchScore * (k1 + 1) / (matchScore + k1 * norm);
    }

    private double titleBonus(String kw, String title) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(title)) {
            return 0;
        }
        String k = kw.toLowerCase();
        String t = title.toLowerCase();
        if (t.equals(k)) {
            return rankingProperties.getWeights().getBonusExact();
        }
        if (t.startsWith(k)) {
            return rankingProperties.getWeights().getBonusPrefix();
        }
        return t.contains(k) ? rankingProperties.getWeights().getBonusContains() : 0;
    }

    private double creatorBonus(String kw, String creator) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(creator)) {
            return 0;
        }
        String k = kw.toLowerCase();
        String c = creator.toLowerCase();
        if (c.equals(k)) {
            return rankingProperties.getWeights().getCreator() * rankingProperties.getWeights().getBonusExact();
        }
        return c.contains(k) ? rankingProperties.getWeights().getCreator() * rankingProperties.getWeights().getBonusContains() : 0;
    }

    private double categoryBonus(String kw, String category) {
        if (!StringUtils.hasText(kw) || !StringUtils.hasText(category)) {
            return 0;
        }
        return category.toLowerCase().contains(kw.toLowerCase())
            ? rankingProperties.getWeights().getCategory() * rankingProperties.getWeights().getBonusContains()
            : 0;
    }

    private double tagMatchScore(Long contentId, int ctNum, String kw) {
        String sql = "SELECT COUNT(*) FROM content_tag ct JOIN tag t ON t.id = ct.tag_id WHERE ct.content_id = ? AND ct.content_type = ? AND t.name LIKE ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, contentId, ctNum, "%" + kw + "%");
        double bonusTagHit = rankingProperties.getWeights().getBonusTagHit();
        double wTag = rankingProperties.getWeights().getTag();
        return (count == null ? 0 : count) * bonusTagHit * wTag;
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

    private String normalizePinyinKeyword(String kw) {
        if (!StringUtils.hasText(kw)) {
            return "";
        }
        return toFullPinyin(kw);
    }

    private int levenshtein(String a, String b) {
        if (a == null || b == null) {
            return Integer.MAX_VALUE;
        }
        int m = a.length();
        int n = b.length();
        int maxEditDistance = rankingProperties.getRecall().getMaxEditDistance();
        if (Math.abs(m - n) > maxEditDistance) {
            return maxEditDistance + 1;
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
        String key = ContentTypeMappings.codeToKey(ctNum);
        return key != null ? key : "anime";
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

    private List<ContentCardVO> fetchContentSlice(String keyword,
                                                  Integer contentType,
                                                  String sort,
                                                  String timeRange,
                                                  int offset,
                                                  int size,
                                                  KeywordProfile keywordProfile) {
        List<ContentCardVO> list = fetchContentSliceByMode(keyword, contentType, sort, timeRange, offset, size, keywordProfile, true);
        if (list.isEmpty()) {
            list = fetchContentSliceByMode(keyword, contentType, sort, timeRange, offset, size, keywordProfile, false);
        }
        return list == null ? Collections.emptyList() : list;
    }

    private ContentPageResult queryContentPage(String keyword,
                                               Integer contentType,
                                               String sort,
                                               String timeRange,
                                               int offset,
                                               int size,
                                               KeywordProfile keywordProfile,
                                               boolean titleOnly) {
        List<ContentCardVO> items = searchContentByMode(keyword, contentType, sort, timeRange, offset, size, titleOnly);
        Long total = countContentByMode(keyword, contentType, timeRange, titleOnly);
        if ((total == null || total <= 0) && keywordProfile.shouldFallbackToChinese()) {
            String fallbackKeyword = keywordProfile.getChineseKeyword();
            items = searchContentByMode(fallbackKeyword, contentType, sort, timeRange, offset, size, titleOnly);
            total = countContentByMode(fallbackKeyword, contentType, timeRange, titleOnly);
        }
        if (items == null) {
            items = Collections.emptyList();
        }
        if (total == null) {
            total = 0L;
        }
        items = applyUnifiedCardRanking(items, keywordProfile, titleOnly);
        markMatchMode(items, titleOnly ? MATCH_MODE_TITLE : MATCH_MODE_EXPANDED);
        return new ContentPageResult(items, total);
    }

    private List<ContentCardVO> fetchContentSliceByMode(String keyword,
                                                        Integer contentType,
                                                        String sort,
                                                        String timeRange,
                                                        int offset,
                                                        int size,
                                                        KeywordProfile keywordProfile,
                                                        boolean titleOnly) {
        List<ContentCardVO> list = searchContentByMode(keyword, contentType, sort, timeRange, offset, size, titleOnly);
        list = applyUnifiedCardRanking(list, keywordProfile, titleOnly);
        if ((list == null || list.isEmpty()) && keywordProfile.shouldFallbackToChinese()) {
            list = searchContentByMode(keywordProfile.getChineseKeyword(), contentType, sort, timeRange, offset, size, titleOnly);
            list = applyUnifiedCardRanking(list, keywordProfile, titleOnly);
        }
        markMatchMode(list, titleOnly ? MATCH_MODE_TITLE : MATCH_MODE_EXPANDED);
        return list == null ? Collections.emptyList() : list;
    }

    private List<ContentCardVO> searchContentByMode(String keyword,
                                                    Integer contentType,
                                                    String sort,
                                                    String timeRange,
                                                    int offset,
                                                    int size,
                                                    boolean titleOnly) {
        if (titleOnly) {
            return searchMapper.searchContent(keyword, contentType, sort, timeRange,
                rankingProperties.getCardScore().getTitle(),
                rankingProperties.getCardScore().getCreator(),
                rankingProperties.getCardScore().getTag(),
                offset, size);
        }
        return searchMapper.searchContentExpanded(keyword, contentType, sort, timeRange,
            rankingProperties.getCardScore().getTitle(),
            rankingProperties.getCardScore().getCreator(),
            rankingProperties.getCardScore().getTag(),
            offset, size);
    }

    private Long countContentByMode(String keyword, Integer contentType, String timeRange, boolean titleOnly) {
        if (titleOnly) {
            return searchMapper.countContent(keyword, contentType, timeRange,
                rankingProperties.getCardScore().getTitle(),
                rankingProperties.getCardScore().getCreator(),
                rankingProperties.getCardScore().getTag());
        }
        return searchMapper.countContentExpanded(keyword, contentType, timeRange,
            rankingProperties.getCardScore().getTitle(),
            rankingProperties.getCardScore().getCreator(),
            rankingProperties.getCardScore().getTag());
    }

    private void markMatchMode(List<ContentCardVO> items, String matchMode) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (ContentCardVO item : items) {
            if (item != null) {
                item.setMatchMode(matchMode);
            }
        }
    }

    private List<ContentCardVO> applyUnifiedCardRanking(List<ContentCardVO> items, KeywordProfile keywordProfile, boolean enforceTitleMatch) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }
        String requiredTitleToken = enforceTitleMatch ? buildRequiredTitleToken(keywordProfile) : "";
        boolean shouldFilterByTitle = enforceTitleMatch && StringUtils.hasText(requiredTitleToken);
        double maxHot = items.stream()
            .mapToDouble(card -> card.getViewCount() == null ? 0D : card.getViewCount().doubleValue())
            .max()
            .orElse(1D);
        if (maxHot <= 0) {
            maxHot = 1D;
        }
        for (ContentCardVO item : items) {
            if (item == null) {
                continue;
            }
            double relevance = item.getScore() == null ? 0D : item.getScore();
            double hotNorm = (item.getViewCount() == null ? 0D : item.getViewCount().doubleValue()) / maxHot;
            double freshNorm = 0D;
            LocalDateTime createTime = item.getCreateTime();
            if (createTime != null) {
                long days = Math.max(0, Duration.between(createTime, LocalDateTime.now()).toDays());
                freshNorm = 1.0 / Math.pow(days + 1, 0.3);
            }
            double finalScore = relevance * rankingProperties.getMix().getRelevance()
                + hotNorm * rankingProperties.getCardScore().getHot()
                + freshNorm * rankingProperties.getCardScore().getFresh();
            item.setScore(finalScore);
        }
        return items.stream()
            .filter(item -> item != null && item.getScore() != null && item.getScore() > 0D)
            .filter(item -> !shouldFilterByTitle || titleContainsKeyword(item.getTitle(), requiredTitleToken))
            .collect(Collectors.toList());
    }

    private String buildRequiredTitleToken(KeywordProfile keywordProfile) {
        if (keywordProfile == null) {
            return "";
        }
        if (keywordProfile.hasChinese()) {
            return normalizeMatchText(keywordProfile.getChineseKeyword());
        }
        if (keywordProfile.hasLatin()) {
            return normalizeMatchText(keywordProfile.getLatinKeyword());
        }
        return "";
    }

    private boolean titleContainsKeyword(String title, String keywordToken) {
        if (!StringUtils.hasText(keywordToken)) {
            return true;
        }
        if (!StringUtils.hasText(title)) {
            return false;
        }
        return normalizeMatchText(title).contains(keywordToken);
    }

    private String normalizeMatchText(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        StringBuilder normalized = new StringBuilder(text.length());
        for (char c : text.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c) || isChineseChar(c)) {
                normalized.append(c);
            }
        }
        return normalized.toString();
    }

    private boolean shouldUseEditDistanceFuzzy(String keyword) {
        return normalizeMatchText(keyword).length() >= MIN_EDIT_DISTANCE_KEYWORD_LENGTH;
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
        return ContentTypeMappings.uiTypeToContentCode(type);
    }

    private String defaultSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return "relevance";
        }
        String v = sort.trim().toLowerCase();
        if ("latest".equals(v) || "newest".equals(v)) {
            return "newest";
        }
        if ("hot".equals(v) || "popular".equals(v)) {
            return "popular";
        }
        return "relevance";
    }

    private String defaultTimeRange(String timeRange) {
        return StringUtils.hasText(timeRange) ? timeRange : "all";
    }

    private ContentCardVO firstOrNull(List<ContentCardVO> list) {
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    private void fillEmptySlicesByRecall(com.acgn.dto.search.SearchResultVO vo, String keyword) {
        if (!StringUtils.hasText(keyword) || vo == null) {
            return;
        }
        if (vo.getTopResult() == null) {
            vo.setTopResult(firstOrNull(recallContentCards(keyword, null, 1, 1)));
        }
        if (vo.getAnimeList() == null || vo.getAnimeList().isEmpty()) {
            vo.setAnimeList(recallContentCards(keyword, ContentType.ANIME.getCode(), 1, 6));
        }
        if (vo.getComicList() == null || vo.getComicList().isEmpty()) {
            vo.setComicList(recallContentCards(keyword, ContentType.COMIC.getCode(), 1, 6));
        }
        if (vo.getNovelList() == null || vo.getNovelList().isEmpty()) {
            vo.setNovelList(recallContentCards(keyword, ContentType.NOVEL.getCode(), 1, 6));
        }
        if (vo.getGameList() == null || vo.getGameList().isEmpty()) {
            vo.setGameList(recallContentCards(keyword, ContentType.GAME.getCode(), 1, 6));
        }
        if (vo.getMusicList() == null || vo.getMusicList().isEmpty()) {
            vo.setMusicList(recallContentCards(keyword, ContentType.MUSIC.getCode(), 1, 6));
        }
    }

    private List<ContentCardVO> recallContentCards(String keyword, Integer contentTypeCode, int page, int size) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        String typeKey = contentTypeCode == null ? null : ContentTypeMappings.codeToKey(contentTypeCode);
        List<com.acgn.service.search.SearchResultVO> recalled = search(keyword, typeKey, page, size);
        if (recalled == null || recalled.isEmpty()) {
            return Collections.emptyList();
        }
        List<ContentCardVO> cards = new ArrayList<>(recalled.size());
        for (com.acgn.service.search.SearchResultVO item : recalled) {
            if (item == null || item.getContentId() == null) {
                continue;
            }
            Integer mappedType = ContentTypeMappings.keyToContentCode(item.getContentType());
            if (mappedType == null) {
                mappedType = contentTypeCode;
            }
            ContentCardVO card = new ContentCardVO()
                .setId(item.getContentId())
                .setTitle(item.getTitle())
                .setContentType(mappedType)
                .setCoverUrl(item.getCoverUrl())
                .setScore(item.getRelevanceScore());
            cards.add(card);
        }
        return cards;
    }

    private KeywordProfile analyzeKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return KeywordProfile.empty();
        }
        String source = keyword.trim();
        StringBuilder chinese = new StringBuilder();
        StringBuilder latin = new StringBuilder();
        for (char c : source.toCharArray()) {
            if (isChineseChar(c)) {
                chinese.append(c);
            } else if (Character.isLetter(c)) {
                latin.append(Character.toLowerCase(c));
            }
        }
        return new KeywordProfile(source, chinese.toString(), latin.toString(), normalizePinyinKeyword(source));
    }

    private boolean isChineseChar(char c) {
        Character.UnicodeScript script = Character.UnicodeScript.of(c);
        return script == Character.UnicodeScript.HAN;
    }

    private static class ContentPageResult {
        private final List<ContentCardVO> items;
        private final long total;

        private ContentPageResult(List<ContentCardVO> items, Long total) {
            this.items = items == null ? Collections.emptyList() : items;
            this.total = total == null ? 0L : total;
        }
    }

    private static class FuzzyResult {
        private final List<com.acgn.service.search.SearchResultVO> items = new ArrayList<>();
        private String suggestKeyword;
    }

    private static class KeywordProfile {
        private final String source;
        private final String chineseKeyword;
        private final String latinKeyword;
        private final String pinyinKeyword;

        private KeywordProfile(String source, String chineseKeyword, String latinKeyword, String pinyinKeyword) {
            this.source = source;
            this.chineseKeyword = chineseKeyword;
            this.latinKeyword = latinKeyword;
            this.pinyinKeyword = pinyinKeyword;
        }

        private static KeywordProfile empty() {
            return new KeywordProfile("", "", "", "");
        }

        private boolean hasLatin() {
            return StringUtils.hasText(latinKeyword);
        }

        private boolean hasChinese() {
            return StringUtils.hasText(chineseKeyword);
        }

        private boolean shouldFallbackToChinese() {
            return StringUtils.hasText(chineseKeyword) && hasLatin();
        }

        private String getChineseKeyword() {
            return chineseKeyword;
        }

        private String getLatinKeyword() {
            return latinKeyword;
        }

        private String getPinyinKeyword() {
            return StringUtils.hasText(pinyinKeyword) ? pinyinKeyword : source.toLowerCase();
        }
    }
}
