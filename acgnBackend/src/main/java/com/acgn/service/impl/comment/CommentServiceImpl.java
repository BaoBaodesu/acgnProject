package com.acgn.service.impl.comment;

import com.acgn.dto.comment.CommentPageVO;
import com.acgn.dto.comment.CommentPostRequest;
import com.acgn.dto.comment.CommentVO;
import com.acgn.common.ContentType;
import com.acgn.entity.Anime;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Comment;
import com.acgn.entity.CommentReport;
import com.acgn.entity.CommentStats;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Game;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.User;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.CommentTargetType;
import com.acgn.mapper.AnimeMapper;
import com.acgn.mapper.CommentMapper;
import com.acgn.mapper.CommentReportMapper;
import com.acgn.mapper.CommentStatsMapper;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.ComicMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.NovelMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.notify.NotificationService;
import com.acgn.service.comment.CommentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private static final int COMMENT_CONTENT_TYPE = 99;
    private static final int ACTION_LIKE = 2;
    private static final int ACTION_DISLIKE = 5;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CommentMapper commentMapper;
    private final CommentStatsMapper commentStatsMapper;
    private final CommentReportMapper commentReportMapper;
    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final UserMapper userMapper;
    private final AnimeMapper animeMapper;
    private final ComicMapper comicMapper;
    private final NovelMapper novelMapper;
    private final GameMapper gameMapper;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ComicChapterMapper comicChapterMapper;
    private final NovelChapterMapper novelChapterMapper;
    private final NotificationService notificationService;

    @Override
    public CommentVO postComment(Long userId, CommentPostRequest req) {
        validatePostRequest(req);
        if (!CommentTargetType.isValid(req.getTargetType())) {
            throw new IllegalArgumentException("评论目标类型不合法");
        }
        TargetInfo targetInfo = resolveTargetInfo(req.getTargetType(), req.getTargetId());
        if (targetInfo == null) {
            throw new IllegalArgumentException("目标内容不存在");
        }

        Comment comment = new Comment();
        comment.setTargetId(req.getTargetId());
        comment.setTargetType(req.getTargetType());
        comment.setUserId(userId);
        comment.setParentId(req.getParentId());
        comment.setContent(req.getContent());
        comment.setLikeCount(0L);
        comment.setUnlikeCount(0L);
        comment.setIsPinned(0);
        comment.setStatus(0);
        comment.setIsDeleted(0);
        commentMapper.insert(comment);
        triggerReplyNotification(comment, targetInfo);

        incrementContentCommentCount(targetInfo, 1);

        Comment parent = null;
        Map<Long, User> userMap = new HashMap<>();
        userMap.put(userId, fetchUser(userId));
        if (comment.getParentId() != null) {
            parent = commentMapper.selectById(comment.getParentId());
            if (parent != null && parent.getUserId() != null) {
                userMap.put(parent.getUserId(), fetchUser(parent.getUserId()));
            }
        }
        return buildCommentVO(comment, userMap, Collections.emptySet(), Collections.emptySet(),
                Collections.emptySet(), 0, parent);
    }

    @Override
    public CommentPageVO listComments(Integer targetType, Long targetId, int page, int size, String order, Long currentUserId) {
        Page<Comment> mpPage = new Page<>(page, size);
        LambdaQueryWrapper<Comment> query = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .and(wrapper -> wrapper.isNull(Comment::getParentId).or().eq(Comment::getParentId, 0L))
                .eq(Comment::getStatus, 0)
                .eq(Comment::getIsDeleted, 0);
        applyOrder(query, order);
        commentMapper.selectPage(mpPage, query);

        return buildPageVO(mpPage, currentUserId);
    }

    @Override
    public CommentPageVO listCommentTree(Integer targetType, Long targetId, int page, int size, String order, int replySize, Long currentUserId) {
        Page<Comment> mpPage = new Page<>(page, size);
        LambdaQueryWrapper<Comment> query = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .and(wrapper -> wrapper.isNull(Comment::getParentId).or().eq(Comment::getParentId, 0L))
                .eq(Comment::getStatus, 0)
                .eq(Comment::getIsDeleted, 0);
        applyOrder(query, order);
        commentMapper.selectPage(mpPage, query);

        CommentPageVO pageVO = buildPageVO(mpPage, currentUserId);
        if (CollectionUtils.isEmpty(pageVO.getList())) {
            return pageVO;
        }

        List<Long> parentIds = pageVO.getList().stream().map(CommentVO::getId).collect(Collectors.toList());
        Map<Long, Integer> replyCountMap = new HashMap<>();
        for (Long parentId : parentIds) {
            int count = Math.toIntExact(commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getParentId, parentId)
                    .eq(Comment::getStatus, 0)
                    .eq(Comment::getIsDeleted, 0)));
            replyCountMap.put(parentId, count);
        }

        Map<Long, List<CommentVO>> repliesMap = new HashMap<>();
        for (Long parentId : parentIds) {
            Page<Comment> replyPage = new Page<>(1, replySize);
            LambdaQueryWrapper<Comment> replyQuery = new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getParentId, parentId)
                    .eq(Comment::getStatus, 0)
                    .eq(Comment::getIsDeleted, 0);
            applyReplyOrder(replyQuery, order);
            commentMapper.selectPage(replyPage, replyQuery);
            CommentPageVO replyVO = buildPageVO(replyPage, currentUserId);
            repliesMap.put(parentId, replyVO.getList());
        }

        for (CommentVO vo : pageVO.getList()) {
            vo.setReplyTotal(replyCountMap.getOrDefault(vo.getId(), 0));
            vo.setReplies(repliesMap.getOrDefault(vo.getId(), Collections.emptyList()));
        }

        return pageVO;
    }

    @Override
    public CommentPageVO listReplies(Long parentCommentId, int page, int size, String order, Long currentUserId) {
        Page<Comment> mpPage = new Page<>(page, size);
        LambdaQueryWrapper<Comment> query = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getParentId, parentCommentId)
                .eq(Comment::getStatus, 0)
                .eq(Comment::getIsDeleted, 0);
        applyReplyOrder(query, order);
        commentMapper.selectPage(mpPage, query);
        return buildPageVO(mpPage, currentUserId);
    }

    @Override
    public CommentPageVO listUserComments(Long userId, int page, int size) {
        Page<Comment> mpPage = new Page<>(page, size);
        LambdaQueryWrapper<Comment> query = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, userId)
                .eq(Comment::getStatus, 0)
                .eq(Comment::getIsDeleted, 0)
                .orderByDesc(Comment::getCreateTime);
        commentMapper.selectPage(mpPage, query);
        return buildPageVO(mpPage, userId);
    }

    @Override
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || !isPublicVisible(comment)) {
            throw new IllegalArgumentException("评论不存在或已删除");
        }

        if (!Objects.equals(comment.getUserId(), userId)) {
            User operator = fetchUser(userId);
            if (operator == null || operator.getRole() == null || operator.getRole() == 0) {
                throw new IllegalArgumentException("没有权限删除该评论");
            }
        }

        physicalDeleteCommentTree(commentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void physicalDeleteCommentTree(Long commentId) {
        List<Comment> subtree = loadCommentSubtree(commentId);
        if (subtree.isEmpty()) {
            throw new IllegalArgumentException("评论不存在");
        }
        Comment root = subtree.get(0);
        Set<Long> ids = subtree.stream().map(Comment::getId).collect(Collectors.toSet());
        int visibleCount = 0;
        for (Comment c : subtree) {
            if (isPublicVisible(c)) {
                visibleCount++;
            }
        }
        TargetInfo targetInfo = resolveTargetInfo(root.getTargetType(), root.getTargetId());

        userActionMapper.delete(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentType, COMMENT_CONTENT_TYPE)
                .in(UserAction::getContentId, ids));
        commentStatsMapper.deleteBatchIds(ids);
        commentMapper.deleteBatchIds(ids);

        if (targetInfo != null && visibleCount > 0) {
            incrementContentCommentCount(targetInfo, -visibleCount);
        }
    }

    private List<Comment> loadCommentSubtree(Long rootId) {
        Comment root = commentMapper.selectById(rootId);
        if (root == null) {
            return Collections.emptyList();
        }
        List<Comment> out = new ArrayList<>();
        List<Long> todo = new ArrayList<>();
        todo.add(rootId);
        for (int i = 0; i < todo.size(); i++) {
            Long id = todo.get(i);
            Comment node = Objects.equals(id, root.getId()) ? root : commentMapper.selectById(id);
            if (node == null) {
                continue;
            }
            out.add(node);
            List<Comment> children = commentMapper.selectList(
                    new LambdaQueryWrapper<Comment>().eq(Comment::getParentId, id));
            for (Comment ch : children) {
                todo.add(ch.getId());
            }
        }
        return out;
    }

    private boolean isPublicVisible(Comment c) {
        return c != null && Objects.equals(c.getStatus(), 0) && !Objects.equals(c.getIsDeleted(), 1);
    }

    @Override
    public void likeComment(Long userId, Long commentId) {
        Comment comment = requireActiveComment(commentId);

        UserAction existingLike = findUserAction(userId, commentId, ACTION_LIKE);
        if (existingLike != null) {
            return;
        }
        UserAction existingDislike = findUserAction(userId, commentId, ACTION_DISLIKE);
        if (existingDislike != null) {
            userActionMapper.deleteById(existingDislike.getId());
            adjustLikeCounts(commentId, 0, -1);
        }

        insertAction(userId, commentId, ACTION_LIKE);
        adjustLikeCounts(commentId, 1, 0);
        TargetInfo likeTargetInfo = resolveTargetInfo(comment.getTargetType(), comment.getTargetId());
        Long contentId = likeTargetInfo != null ? likeTargetInfo.getContentId() : comment.getTargetId();
        notificationService.sendCommentLike(userId, comment.getUserId(), commentId,
                comment.getTargetType(), comment.getTargetId(), contentId);
    }

    @Override
    public void cancelLikeComment(Long userId, Long commentId) {
        requireActiveComment(commentId);
        UserAction existing = findUserAction(userId, commentId, ACTION_LIKE);
        if (existing == null) {
            return;
        }
        userActionMapper.deleteById(existing.getId());
        adjustLikeCounts(commentId, -1, 0);
    }

    @Override
    public void dislikeComment(Long userId, Long commentId) {
        Comment comment = requireActiveComment(commentId);

        UserAction existingDislike = findUserAction(userId, commentId, ACTION_DISLIKE);
        if (existingDislike != null) {
            return;
        }
        UserAction existingLike = findUserAction(userId, commentId, ACTION_LIKE);
        if (existingLike != null) {
            userActionMapper.deleteById(existingLike.getId());
            adjustLikeCounts(commentId, -1, 0);
        }

        insertAction(userId, commentId, ACTION_DISLIKE);
        adjustLikeCounts(commentId, 0, 1);
    }

    @Override
    public void cancelDislikeComment(Long userId, Long commentId) {
        requireActiveComment(commentId);
        UserAction existing = findUserAction(userId, commentId, ACTION_DISLIKE);
        if (existing == null) {
            return;
        }
        userActionMapper.deleteById(existing.getId());
        adjustLikeCounts(commentId, 0, -1);
    }

    @Override
    public void reportComment(Long userId, Long commentId, String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("举报原因不能为空");
        }
        Comment comment = requireActiveComment(commentId);
        if (Objects.equals(comment.getUserId(), userId)) {
            throw new IllegalArgumentException("不能举报自己的评论");
        }
        CommentReport existing = commentReportMapper.selectOne(new LambdaQueryWrapper<CommentReport>()
                .eq(CommentReport::getCommentId, commentId)
                .eq(CommentReport::getReporterId, userId)
                .eq(CommentReport::getStatus, 0)
                .last("limit 1"));
        if (existing != null) {
            throw new IllegalArgumentException("该评论已举报，请勿重复提交");
        }
        CommentReport report = new CommentReport();
        report.setCommentId(commentId);
        report.setReporterId(userId);
        report.setReason(reason.trim());
        report.setStatus(0);
        report.setCreateTime(LocalDateTime.now());
        commentReportMapper.insert(report);
    }

    private void triggerReplyNotification(Comment comment, TargetInfo targetInfo) {
        if (comment == null || comment.getParentId() == null || comment.getUserId() == null) {
            return;
        }
        Comment parent = commentMapper.selectById(comment.getParentId());
        if (parent == null || parent.getUserId() == null || Objects.equals(parent.getUserId(), comment.getUserId())) {
            return;
        }
        if (Objects.equals(parent.getIsDeleted(), 1) || !Objects.equals(parent.getStatus(), 0)) {
            return;
        }
        Long contentId = targetInfo != null ? targetInfo.getContentId() : comment.getTargetId();
        notificationService.sendCommentReply(
                comment.getUserId(),
                parent.getUserId(),
                comment.getId(),
                parent.getId(),
                comment.getTargetType(),
                comment.getTargetId(),
                contentId,
                comment.getContent()
        );
    }

    private String brief(String content, int maxLen) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String trim = content.trim();
        if (trim.length() <= maxLen) {
            return trim;
        }
        return trim.substring(0, maxLen) + "…";
    }

    private Integer mapTargetToContentType(Integer targetType) {
        if (targetType == null) {
            return null;
        }
        if (Objects.equals(targetType, CommentTargetType.ANIME.getCode()) || Objects.equals(targetType, CommentTargetType.EPISODE.getCode())) {
            return ContentType.ANIME.getCode();
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC.getCode()) || Objects.equals(targetType, CommentTargetType.COMIC_CHAPTER.getCode())) {
            return ContentType.COMIC.getCode();
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL.getCode()) || Objects.equals(targetType, CommentTargetType.NOVEL_CHAPTER.getCode())) {
            return ContentType.NOVEL.getCode();
        }
        if (Objects.equals(targetType, CommentTargetType.GAME.getCode())) {
            return ContentType.GAME.getCode();
        }
        if (Objects.equals(targetType, CommentTargetType.GAME_NEWS.getCode())) {
            return ContentType.GAME_NEWS.getCode();
        }
        return null;
    }

    private String buildContentRoute(Integer targetType, Long targetId) {
        if (targetId == null) {
            return "/";
        }
        if (Objects.equals(targetType, CommentTargetType.ANIME.getCode()) || Objects.equals(targetType, CommentTargetType.EPISODE.getCode())) {
            return "/anime/" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC.getCode()) || Objects.equals(targetType, CommentTargetType.COMIC_CHAPTER.getCode())) {
            return "/comic/" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL.getCode()) || Objects.equals(targetType, CommentTargetType.NOVEL_CHAPTER.getCode())) {
            return "/novel/" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.GAME.getCode())) {
            return "/game/" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.GAME_NEWS.getCode())) {
            return "/game/news/" + targetId;
        }
        return "/";
    }

    private Comment requireActiveComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || Objects.equals(comment.getIsDeleted(), 1) || !Objects.equals(comment.getStatus(), 0)) {
            throw new IllegalArgumentException("评论不存在或不可用");
        }
        return comment;
    }

    private void validatePostRequest(CommentPostRequest req) {
        if (req == null || req.getTargetId() == null || req.getTargetType() == null) {
            throw new IllegalArgumentException("评论目标不能为空");
        }
        if (!StringUtils.hasText(req.getContent())) {
            throw new IllegalArgumentException("评论内容不能为空");
        }
        if (req.getParentId() != null) {
            Comment parent = commentMapper.selectById(req.getParentId());
            if (parent == null || Objects.equals(parent.getIsDeleted(), 1) || !Objects.equals(parent.getStatus(), 0)) {
                throw new IllegalArgumentException("父评论不存在或不可用");
            }
            if (!Objects.equals(parent.getTargetType(), req.getTargetType()) || !Objects.equals(parent.getTargetId(), req.getTargetId())) {
                throw new IllegalArgumentException("回复目标与当前内容不一致");
            }
        }
    }

    private void applyOrder(LambdaQueryWrapper<Comment> query, String order) {
        if ("new".equalsIgnoreCase(order)) {
            query.orderByDesc(Comment::getCreateTime);
        } else {
            query.orderByDesc(Comment::getLikeCount).orderByDesc(Comment::getCreateTime);
        }
    }

    private void applyReplyOrder(LambdaQueryWrapper<Comment> query, String order) {
        if ("hot".equalsIgnoreCase(order)) {
            query.orderByDesc(Comment::getLikeCount).orderByDesc(Comment::getCreateTime);
        } else {
            query.orderByDesc(Comment::getCreateTime);
        }
    }

    private CommentPageVO buildPageVO(Page<Comment> mpPage, Long currentUserId) {
        List<Comment> records = mpPage.getRecords();
        List<CommentVO> list = new ArrayList<>();
        if (!CollectionUtils.isEmpty(records)) {
            Map<Long, User> userMap = fetchUsers(records.stream()
                    .map(Comment::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet()));

            Set<Long> likedIds = new HashSet<>();
            Set<Long> dislikedIds = new HashSet<>();
            Set<Long> reportedIds = new HashSet<>();
            if (currentUserId != null) {
                List<Long> commentIds = records.stream().map(Comment::getId).collect(Collectors.toList());
                List<UserAction> actions = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                        .eq(UserAction::getUid, currentUserId)
                        .eq(UserAction::getContentType, COMMENT_CONTENT_TYPE)
                        .in(UserAction::getContentId, commentIds));
                for (UserAction action : actions) {
                    if (Objects.equals(action.getAction(), ACTION_LIKE)) {
                        likedIds.add(action.getContentId());
                    } else if (Objects.equals(action.getAction(), ACTION_DISLIKE)) {
                        dislikedIds.add(action.getContentId());
                    }
                }
                List<CommentReport> reports = commentReportMapper.selectList(new LambdaQueryWrapper<CommentReport>()
                        .eq(CommentReport::getReporterId, currentUserId)
                        .in(CommentReport::getCommentId, commentIds));
                reportedIds.addAll(reports.stream().map(CommentReport::getCommentId).collect(Collectors.toSet()));
            }

            Set<Long> parentIds = records.stream().map(Comment::getParentId).filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, Comment> parentMap = Collections.emptyMap();
            if (!parentIds.isEmpty()) {
                List<Comment> parents = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                        .in(Comment::getId, parentIds)
                        .eq(Comment::getIsDeleted, 0));
                parentMap = parents.stream().collect(Collectors.toMap(Comment::getId, Function.identity()));
                Set<Long> parentUserIds = parents.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
                if (!parentUserIds.isEmpty()) {
                    Map<Long, User> parentUsers = fetchUsers(parentUserIds);
                    userMap = new HashMap<>(userMap);
                    userMap.putAll(parentUsers);
                }
            }
            for (Comment comment : records) {
                int replyCount = Math.toIntExact(commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getParentId, comment.getId())
                        .eq(Comment::getStatus, 0)
                        .eq(Comment::getIsDeleted, 0)));
                Comment parent = comment.getParentId() != null ? parentMap.get(comment.getParentId()) : null;
                list.add(buildCommentVO(comment, userMap, likedIds, dislikedIds, reportedIds, replyCount, parent));
            }
        }

        CommentPageVO vo = new CommentPageVO();
        vo.setList(list);
        vo.setPage((int) mpPage.getCurrent());
        vo.setSize((int) mpPage.getSize());
        vo.setTotal(mpPage.getTotal());
        return vo;
    }

    private CommentVO buildCommentVO(Comment comment, Map<Long, User> userMap, Set<Long> likedIds,
                                     Set<Long> dislikedIds, Set<Long> reportedIds, int replyCount, Comment parent) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setUserId(comment.getUserId());
        User user = userMap.get(comment.getUserId());
        if (user != null) {
            vo.setUsername(StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername());
            vo.setAvatar(user.getAvatar());
        }
        vo.setContent(comment.getContent());
        vo.setLikeCount(comment.getLikeCount() == null ? 0L : comment.getLikeCount());
        vo.setUnlikeCount(comment.getUnlikeCount() == null ? 0L : comment.getUnlikeCount());
        vo.setPinned(Objects.equals(comment.getIsPinned(), 1));
        vo.setStatus(comment.getStatus());
        vo.setTimeText(comment.getCreateTime() == null ? "" : TIME_FORMATTER.format(comment.getCreateTime()));
        vo.setReplyCount(replyCount);
        vo.setLikedByCurrentUser(likedIds.contains(comment.getId()));
        vo.setDislikedByCurrentUser(dislikedIds.contains(comment.getId()));
        vo.setReportedByCurrentUser(reportedIds.contains(comment.getId()));
        if (comment.getParentId() != null) {
            vo.setParentId(comment.getParentId());
            if (parent != null && parent.getUserId() != null) {
                vo.setReplyToUserId(parent.getUserId());
                User replyToUser = userMap.get(parent.getUserId());
                if (replyToUser != null) {
                    vo.setReplyToUsername(StringUtils.hasText(replyToUser.getNickname()) ? replyToUser.getNickname() : replyToUser.getUsername());
                }
            }
        }
        return vo;
    }

    private Map<Long, User> fetchUsers(Set<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectBatchIds(userIds.stream().map(Long::intValue).collect(Collectors.toSet()));
        return users.stream().collect(Collectors.toMap(user -> Long.valueOf(user.getUid()), Function.identity()));
    }

    private User fetchUser(Long userId) {
        if (userId == null) {
            return null;
        }
        return userMapper.selectById(userId.intValue());
    }

    private UserAction findUserAction(Long userId, Long commentId, int actionType) {
        return userActionMapper.selectOne(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUid, userId)
                .eq(UserAction::getContentType, COMMENT_CONTENT_TYPE)
                .eq(UserAction::getContentId, commentId)
                .eq(UserAction::getAction, actionType)
        );
    }

    private void insertAction(Long userId, Long commentId, int action) {
        UserAction entity = new UserAction();
        entity.setUid(userId);
        entity.setContentId(commentId);
        entity.setContentType(COMMENT_CONTENT_TYPE);
        entity.setAction(action);
        entity.setCreatedAt(LocalDateTime.now());
        userActionMapper.insert(entity);
    }

    private void adjustLikeCounts(Long commentId, long likeDelta, long unlikeDelta) {
        ensureCommentStatsExists(commentId);
        UpdateWrapper<CommentStats> statsUpdate = new UpdateWrapper<>();
        statsUpdate.eq("comment_id", commentId);
        StringBuilder sql = new StringBuilder();
        if (likeDelta != 0) {
            sql.append("like_count = GREATEST(IFNULL(like_count,0)+").append(likeDelta).append(",0)");
        }
        if (unlikeDelta != 0) {
            if (sql.length() > 0) {
                sql.append(", ");
            }
            sql.append("unlike_count = GREATEST(IFNULL(unlike_count,0)+").append(unlikeDelta).append(",0)");
        }
        if (sql.length() > 0) {
            statsUpdate.setSql(sql.toString());
            commentStatsMapper.update(null, statsUpdate);

            UpdateWrapper<Comment> commentUpdate = new UpdateWrapper<>();
            commentUpdate.eq("id", commentId);
            commentUpdate.setSql(sql.toString());
            commentMapper.update(null, commentUpdate);
        }
    }

    private void ensureCommentStatsExists(Long commentId) {
        CommentStats stats = commentStatsMapper.selectById(commentId);
        if (stats == null) {
            CommentStats entity = new CommentStats();
            entity.setCommentId(commentId);
            entity.setLikeCount(0L);
            entity.setUnlikeCount(0L);
            commentStatsMapper.insert(entity);
        }
    }

    private void incrementContentCommentCount(TargetInfo targetInfo, int delta) {
        if (targetInfo == null || targetInfo.getContentId() == null || delta == 0) {
            return;
        }
        UpdateWrapper<ContentStats> update = new UpdateWrapper<>();
        update.eq("content_id", targetInfo.getContentId());
        update.setSql("comment_count = GREATEST(IFNULL(comment_count,0)+" + delta + ",0)");
        int rows = contentStatsMapper.update(null, update);
        if (rows == 0 && delta > 0) {
            ContentStats stats = new ContentStats();
            stats.setContentId(targetInfo.getContentId());
            stats.setContentType(targetInfo.getContentType());
            stats.setCommentCount((long) delta);
            contentStatsMapper.insert(stats);
        }
    }

    private TargetInfo resolveTargetInfo(Integer targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return null;
        }
        if (Objects.equals(targetType, CommentTargetType.EPISODE.getCode())) {
            VideoEpisode episode = videoEpisodeMapper.selectById(targetId);
            if (episode == null || episode.getContentId() == null) {
                return null;
            }
            return new TargetInfo(episode.getContentId(), ContentType.ANIME.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC_CHAPTER.getCode())) {
            ComicChapter chapter = comicChapterMapper.selectById(targetId);
            if (chapter == null || chapter.getContentId() == null) {
                return null;
            }
            return new TargetInfo(chapter.getContentId(), ContentType.COMIC.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL_CHAPTER.getCode())) {
            NovelChapter chapter = novelChapterMapper.selectById(targetId);
            if (chapter == null || chapter.getNovelId() == null) {
                return null;
            }
            return new TargetInfo(chapter.getNovelId(), ContentType.NOVEL.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.ANIME.getCode())) {
            Content content = contentMapper.selectById(targetId);
            if (content != null && Objects.equals(content.getContentType(), ContentType.ANIME.getCode())) {
                return new TargetInfo(content.getId(), ContentType.ANIME.getCode());
            }
            Anime anime = animeMapper.selectById(targetId);
            return anime == null ? null : new TargetInfo(targetId, ContentType.ANIME.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC.getCode())) {
            Content content = contentMapper.selectById(targetId);
            if (content != null && Objects.equals(content.getContentType(), ContentType.COMIC.getCode())) {
                return new TargetInfo(content.getId(), ContentType.COMIC.getCode());
            }
            Comic comic = comicMapper.selectById(targetId);
            return comic == null ? null : new TargetInfo(targetId, ContentType.COMIC.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL.getCode())) {
            Content content = contentMapper.selectById(targetId);
            if (content != null && Objects.equals(content.getContentType(), ContentType.NOVEL.getCode())) {
                return new TargetInfo(content.getId(), ContentType.NOVEL.getCode());
            }
            Novel novel = novelMapper.selectById(targetId);
            return novel == null ? null : new TargetInfo(targetId, ContentType.NOVEL.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.GAME.getCode())) {
            Content content = contentMapper.selectById(targetId);
            if (content != null && Objects.equals(content.getContentType(), ContentType.GAME.getCode())) {
                return new TargetInfo(content.getId(), ContentType.GAME.getCode());
            }
            Game game = gameMapper.selectById(targetId);
            return game == null ? null : new TargetInfo(targetId, ContentType.GAME.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.GAME_NEWS.getCode())) {
            Content content = contentMapper.selectById(targetId);
            if (content != null && Objects.equals(content.getContentType(), ContentType.GAME_NEWS.getCode())) {
                return new TargetInfo(content.getId(), ContentType.GAME_NEWS.getCode());
            }
            return new TargetInfo(targetId, ContentType.GAME_NEWS.getCode());
        }
        return null;
    }

    private static final class TargetInfo {
        private final Long contentId;
        private final Integer contentType;

        private TargetInfo(Long contentId, Integer contentType) {
            this.contentId = contentId;
            this.contentType = contentType;
        }

        private Long getContentId() {
            return contentId;
        }

        private Integer getContentType() {
            return contentType;
        }
    }
}
