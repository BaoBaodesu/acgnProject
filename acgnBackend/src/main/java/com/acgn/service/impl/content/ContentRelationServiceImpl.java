package com.acgn.service.impl.content;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentRelation;
import com.acgn.mapper.ContentRelationMapper;
import com.acgn.service.content.ContentRelationService;
import com.acgn.service.content.ContentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;

@Service
@RequiredArgsConstructor
public class ContentRelationServiceImpl
        extends ServiceImpl<ContentRelationMapper, ContentRelation>
        implements ContentRelationService {

    private static final int ANIME_TYPE = ContentType.ANIME.getCode();
    private static final int COMIC_TYPE = ContentType.COMIC.getCode();
    private static final int NOVEL_TYPE = ContentType.NOVEL.getCode();
    private static final int GAME_TYPE = ContentType.GAME.getCode();
    private static final int ALBUM_TYPE = ContentType.ALBUM.getCode();
    private static final Map<Integer, Set<Integer>> RELATION_RULES = buildRules();

    private final ContentService contentService;

    @Override
    public List<Map<String, Object>> getRelations(Long contentId) {
        List<Map<String, Object>> list = baseMapper.selectRelationsWithContent(contentId);
        if (list == null || list.isEmpty()) {
            // 兼容历史数据：有些旧记录只保存了一边（当前内容作为 target_id）
            List<Map<String, Object>> fallback = baseMapper.selectRelationsWhereTarget(contentId);
            if (fallback != null && !fallback.isEmpty()) {
                return ensureTargetIdAsString(fallback);
            }
        }
        return list == null ? list : ensureTargetIdAsString(list);
    }

    /** 将 target_id 转为字符串，避免前端 JS 解析 Long 时精度丢失 */
    private List<Map<String, Object>> ensureTargetIdAsString(List<Map<String, Object>> list) {
        for (Map<String, Object> m : list) {
            Object tid = m.get("target_id");
            if (tid != null) {
                m.put("target_id", String.valueOf(tid));
            }
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setRelation(Long sourceId, Integer sourceType, Long targetId, Integer targetType) {
        validateSetRelationRequest(sourceId, sourceType, targetId, targetType);
        validateRelationRule(sourceType, targetType);
        validateContentPair(sourceId, sourceType, targetId, targetType);

        baseMapper.deleteBySourceAndTypes(sourceId, sourceType, targetType);
        baseMapper.deleteBySourceAndTypes(targetId, targetType, sourceType);

        ContentRelation forward = new ContentRelation()
                .setSourceId(sourceId)
                .setSourceType(sourceType)
                .setTargetId(targetId)
                .setTargetType(targetType);
        baseMapper.insert(forward);

        ContentRelation reverse = new ContentRelation()
                .setSourceId(targetId)
                .setSourceType(targetType)
                .setTargetId(sourceId)
                .setTargetType(sourceType);
        baseMapper.insert(reverse);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeRelation(Long sourceId, Integer sourceType, Integer targetType) {
        if (sourceId == null || sourceType == null || targetType == null) {
            throw new IllegalArgumentException("关联参数不能为空");
        }

        LambdaQueryWrapper<ContentRelation> qw = new LambdaQueryWrapper<ContentRelation>()
                .eq(ContentRelation::getSourceId, sourceId)
                .eq(ContentRelation::getSourceType, sourceType)
                .eq(ContentRelation::getTargetType, targetType);
        ContentRelation existing = baseMapper.selectOne(qw);

        baseMapper.deleteBySourceAndTypes(sourceId, sourceType, targetType);

        if (existing != null) {
            baseMapper.deleteBySourceAndTypes(existing.getTargetId(), targetType, sourceType);
        }
    }

    @Override
    public List<Map<String, Object>> getRelatedArtists(Long albumContentId) {
        return baseMapper.selectRelatedArtists(albumContentId, ALBUM_TYPE);
    }

    @Override
    public void addRelatedArtist(Long albumContentId, Long personId) {
        baseMapper.insertContentPerson(albumContentId, ALBUM_TYPE, personId);
    }

    @Override
    public void removeRelatedArtist(Long albumContentId, Long personId) {
        baseMapper.deleteContentPerson(albumContentId, ALBUM_TYPE, personId);
    }

    private void validateSetRelationRequest(Long sourceId, Integer sourceType, Long targetId, Integer targetType) {
        if (sourceId == null || sourceType == null || targetId == null || targetType == null) {
            throw new IllegalArgumentException("关联参数不能为空");
        }
        if (Objects.equals(sourceId, targetId) && Objects.equals(sourceType, targetType)) {
            throw new IllegalArgumentException("不允许关联自身内容");
        }
    }

    private void validateContentPair(Long sourceId, Integer sourceType, Long targetId, Integer targetType) {
        Content source = contentService.getById(sourceId);
        if (source == null) {
            throw new IllegalArgumentException("源内容不存在");
        }
        if (!Objects.equals(source.getContentType(), sourceType)) {
            throw new IllegalArgumentException("源内容类型不匹配");
        }

        Content target = contentService.getById(targetId);
        if (target == null) {
            throw new IllegalArgumentException("目标内容不存在");
        }
        if (!Objects.equals(target.getContentType(), targetType)) {
            throw new IllegalArgumentException("目标内容类型不匹配");
        }
    }

    private void validateRelationRule(Integer sourceType, Integer targetType) {
        Set<Integer> sourceTargets = RELATION_RULES.get(sourceType);
        Set<Integer> targetTargets = RELATION_RULES.get(targetType);
        if (sourceTargets == null || targetTargets == null
                || !sourceTargets.contains(targetType)
                || !targetTargets.contains(sourceType)) {
            throw new IllegalArgumentException("不允许建立该类型关联");
        }
    }

    private static Map<Integer, Set<Integer>> buildRules() {
        Map<Integer, Set<Integer>> rules = new HashMap<>();
        rules.put(ANIME_TYPE, asSet(COMIC_TYPE, NOVEL_TYPE, GAME_TYPE, ALBUM_TYPE));
        rules.put(COMIC_TYPE, asSet(ANIME_TYPE, NOVEL_TYPE, GAME_TYPE));
        rules.put(NOVEL_TYPE, asSet(ANIME_TYPE, COMIC_TYPE, GAME_TYPE));
        rules.put(GAME_TYPE, asSet(ANIME_TYPE, COMIC_TYPE, NOVEL_TYPE, ALBUM_TYPE));
        rules.put(ALBUM_TYPE, asSet(ANIME_TYPE, GAME_TYPE));
        return rules;
    }

    private static Set<Integer> asSet(Integer... values) {
        return new HashSet<>(Arrays.asList(values));
    }
}
