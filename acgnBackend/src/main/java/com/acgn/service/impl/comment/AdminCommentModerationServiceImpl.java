package com.acgn.service.impl.comment;

import com.acgn.common.ContentType;
import com.acgn.dto.comment.admin.AdminCommentPinRequest;
import com.acgn.dto.comment.admin.AdminCommentQuery;
import com.acgn.dto.comment.admin.AdminCommentReportProcessRequest;
import com.acgn.dto.comment.admin.AdminCommentReportQuery;
import com.acgn.dto.comment.admin.AdminCommentStatusUpdateRequest;
import com.acgn.entity.Anime;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Comment;
import com.acgn.entity.CommentReport;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Game;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.User;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.CommentTargetType;
import com.acgn.mapper.AnimeMapper;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.ComicMapper;
import com.acgn.mapper.CommentMapper;
import com.acgn.mapper.CommentReportMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.NovelMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.comment.AdminCommentModerationService;
import com.acgn.service.comment.CommentService;
import com.acgn.vo.comment.admin.AdminCommentDetailVO;
import com.acgn.vo.comment.admin.AdminCommentListItemVO;
import com.acgn.vo.comment.admin.AdminCommentReportDetailVO;
import com.acgn.vo.comment.admin.AdminCommentReportItemVO;
import com.acgn.vo.common.PageResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AdminCommentModerationServiceImpl implements AdminCommentModerationService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CommentMapper commentMapper;
    private final CommentService commentService;
    private final CommentReportMapper commentReportMapper;
    private final UserMapper userMapper;
    private final ContentMapper contentMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final AnimeMapper animeMapper;
    private final ComicMapper comicMapper;
    private final NovelMapper novelMapper;
    private final GameMapper gameMapper;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ComicChapterMapper comicChapterMapper;
    private final NovelChapterMapper novelChapterMapper;
    private final JdbcTemplate jdbcTemplate;

    private volatile Boolean commentReportProcessColumnsReady;

    @Override
    public PageResponse<AdminCommentListItemVO> pageComments(AdminCommentQuery query) {
        int pageNo = normalizePage(query.getPage());
        int pageSize = normalizeSize(query.getSize());
        Page<Comment> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        if (query.getTargetType() != null) {
            wrapper.eq(Comment::getTargetType, query.getTargetType());
        }
        if (query.getTargetId() != null) {
            wrapper.eq(Comment::getTargetId, query.getTargetId());
        }
        if (query.getUserId() != null) {
            wrapper.eq(Comment::getUserId, query.getUserId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(Comment::getStatus, query.getStatus());
        }
        if (query.getPinned() != null) {
            wrapper.eq(Comment::getIsPinned, query.getPinned());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Comment::getContent, query.getKeyword().trim());
        }
        wrapper.orderByDesc(Comment::getCreateTime);
        Page<Comment> result = commentMapper.selectPage(page, wrapper);
        return PageResponse.of(buildCommentList(result.getRecords()), result.getTotal(), pageNo, pageSize);
    }

    @Override
    public AdminCommentDetailVO getCommentDetail(Long commentId) {
        Comment comment = requireComment(commentId);
        AdminCommentDetailVO vo = new AdminCommentDetailVO();
        vo.setComment(buildCommentList(Collections.singletonList(comment)).stream().findFirst().orElse(null));
        vo.setReports(listCommentReports(commentId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCommentStatus(Long operatorId, Long commentId, AdminCommentStatusUpdateRequest request) {
        Integer nextStatus = request == null ? null : request.getStatus();
        if (nextStatus == null || (nextStatus != 0 && nextStatus != 1 && nextStatus != 2)) {
            throw new IllegalArgumentException("评论状态不合法");
        }
        if (Objects.equals(nextStatus, 2)) {
            markReportsProcessedByComment(operatorId, commentId, "评论已删除");
            commentService.physicalDeleteCommentTree(commentId);
            return;
        }

        Comment comment = requireComment(commentId);
        if (Objects.equals(nextStatus, 0)) {
            if (isVisible(comment)) {
                throw new IllegalArgumentException("评论已是正常状态");
            }
            LambdaUpdateWrapper<Comment> uw = new LambdaUpdateWrapper<>();
            uw.eq(Comment::getId, commentId)
                    .set(Comment::getStatus, 0)
                    .set(Comment::getIsDeleted, 0)
                    .set(Comment::getUpdateTime, LocalDateTime.now());
            int rows = commentMapper.update(null, uw);
            if (rows == 0) {
                throw new IllegalArgumentException("评论不存在");
            }
            adjustContentCommentCount(comment, false, true);
            return;
        }

        boolean wasVisible = isVisible(comment);
        LambdaUpdateWrapper<Comment> uw = new LambdaUpdateWrapper<>();
        uw.eq(Comment::getId, commentId)
                .set(Comment::getStatus, 1)
                .set(Comment::getIsDeleted, 1)
                .set(Comment::getUpdateTime, LocalDateTime.now());
        int rows = commentMapper.update(null, uw);
        if (rows == 0) {
            throw new IllegalArgumentException("评论不存在");
        }
        adjustContentCommentCount(comment, wasVisible, false);
        markReportsProcessedByComment(operatorId, commentId, "评论已处理");
    }

    @Override
    public void updateCommentPin(Long commentId, AdminCommentPinRequest request) {
        Comment comment = requireComment(commentId);
        if (!isVisible(comment)) {
            throw new IllegalArgumentException("已隐藏的评论不可置顶");
        }
        boolean pinned = request != null && Boolean.TRUE.equals(request.getPinned());
        Comment update = new Comment();
        update.setId(commentId);
        update.setIsPinned(pinned ? 1 : 0);
        update.setUpdateTime(LocalDateTime.now());
        commentMapper.updateById(update);
    }

    @Override
    public PageResponse<AdminCommentReportItemVO> pageReports(AdminCommentReportQuery query) {
        int pageNo = normalizePage(query.getPage());
        int pageSize = normalizeSize(query.getSize());
        Page<CommentReport> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<CommentReport> wrapper = buildReportQueryWrapper();
        if (query.getStatus() != null) {
            wrapper.eq(CommentReport::getStatus, query.getStatus());
        }
        if (query.getCommentId() != null) {
            wrapper.eq(CommentReport::getCommentId, query.getCommentId());
        }
        if (query.getReporterId() != null) {
            wrapper.eq(CommentReport::getReporterId, query.getReporterId());
        }

        Set<Long> filteredCommentIds = filterCommentIds(query);
        if (filteredCommentIds != null) {
            if (filteredCommentIds.isEmpty()) {
                return PageResponse.of(Collections.emptyList(), 0, pageNo, pageSize);
            }
            wrapper.in(CommentReport::getCommentId, filteredCommentIds);
        }
        wrapper.orderByDesc(CommentReport::getCreateTime);
        Page<CommentReport> result = commentReportMapper.selectPage(page, wrapper);
        List<AdminCommentReportItemVO> records = buildReportList(result.getRecords());
        return PageResponse.of(records, result.getTotal(), pageNo, pageSize);
    }

    @Override
    public AdminCommentReportDetailVO getReportDetail(Long reportId) {
        CommentReport report = requireReport(reportId);
        AdminCommentReportDetailVO vo = new AdminCommentReportDetailVO();
        vo.setReport(buildReportList(Collections.singletonList(report)).stream().findFirst().orElse(null));
        Comment comment = commentMapper.selectById(report.getCommentId());
        vo.setComment(comment == null ? null : buildCommentList(Collections.singletonList(comment)).stream().findFirst().orElse(null));
        return vo;
    }

    @Override
    public List<AdminCommentReportItemVO> listCommentReports(Long commentId) {
        List<CommentReport> reports = commentReportMapper.selectList(buildReportQueryWrapper()
                .eq(CommentReport::getCommentId, commentId)
                .orderByDesc(CommentReport::getCreateTime));
        return buildReportList(reports);
    }

    @Override
    public void resolveReport(Long operatorId, Long reportId, AdminCommentReportProcessRequest request) {
        CommentReport report = requireReport(reportId);
        if (!Objects.equals(report.getStatus(), 0)) {
            throw new IllegalArgumentException("举报已处理");
        }
        String action = request == null ? null : request.getAction();
        if (!StringUtils.hasText(action)) {
            action = "NONE";
        }
        String normalized = action.trim().toUpperCase();
        if (!Objects.equals(normalized, "NONE") && !Objects.equals(normalized, "HIDE") && !Objects.equals(normalized, "DELETE")) {
            throw new IllegalArgumentException("处理动作不合法");
        }
        if (Objects.equals(normalized, "HIDE")) {
            AdminCommentStatusUpdateRequest statusRequest = new AdminCommentStatusUpdateRequest();
            statusRequest.setStatus(1);
            updateCommentStatus(operatorId, report.getCommentId(), statusRequest);
        } else if (Objects.equals(normalized, "DELETE")) {
            AdminCommentStatusUpdateRequest statusRequest = new AdminCommentStatusUpdateRequest();
            statusRequest.setStatus(2);
            updateCommentStatus(operatorId, report.getCommentId(), statusRequest);
        }
        CommentReport update = new CommentReport();
        update.setId(reportId);
        update.setStatus(1);
        applyReportProcessMetadata(update, operatorId, buildProcessRemark(normalized, request == null ? null : request.getRemark()));
        commentReportMapper.updateById(update);
    }

    @Override
    public void rejectReport(Long operatorId, Long reportId, AdminCommentReportProcessRequest request) {
        CommentReport report = requireReport(reportId);
        if (!Objects.equals(report.getStatus(), 0)) {
            throw new IllegalArgumentException("举报已处理");
        }
        CommentReport update = new CommentReport();
        update.setId(reportId);
        update.setStatus(2);
        applyReportProcessMetadata(update, operatorId, StringUtils.hasText(request == null ? null : request.getRemark())
                ? request.getRemark().trim() : "审核驳回");
        commentReportMapper.updateById(update);
    }

    private List<AdminCommentListItemVO> buildCommentList(List<Comment> comments) {
        if (CollectionUtils.isEmpty(comments)) {
            return Collections.emptyList();
        }
        Set<Long> userIds = comments.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> parentIds = comments.stream().map(Comment::getParentId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!parentIds.isEmpty()) {
            List<Comment> parents = commentMapper.selectBatchIds(parentIds);
            userIds.addAll(parents.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet()));
        }
        Map<Long, User> userMap = fetchUsers(userIds);
        Map<Long, Comment> parentMap = parentIds.isEmpty()
                ? Collections.emptyMap()
                : commentMapper.selectBatchIds(parentIds).stream().collect(Collectors.toMap(Comment::getId, Function.identity()));
        Set<Long> commentIds = comments.stream().map(Comment::getId).collect(Collectors.toSet());
        Map<Long, Integer> reportCountMap = buildReportCountMap(commentIds);
        Map<Long, Integer> replyCountMap = buildReplyCountMap(commentIds);

        List<AdminCommentListItemVO> result = new ArrayList<>();
        for (Comment comment : comments) {
            AdminCommentListItemVO vo = new AdminCommentListItemVO();
            vo.setId(comment.getId());
            vo.setTargetType(comment.getTargetType());
            vo.setTargetId(comment.getTargetId());
            vo.setTargetLabel(resolveTargetLabel(comment.getTargetType(), comment.getTargetId()));
            vo.setUserId(comment.getUserId());
            User user = userMap.get(comment.getUserId());
            vo.setUsername(displayName(user));
            vo.setAvatar(user == null ? null : user.getAvatar());
            vo.setContent(comment.getContent());
            vo.setLikeCount(defaultLong(comment.getLikeCount()));
            vo.setUnlikeCount(defaultLong(comment.getUnlikeCount()));
            vo.setPinned(Objects.equals(comment.getIsPinned(), 1));
            vo.setStatus(comment.getStatus());
            vo.setParentId(comment.getParentId());
            Comment parent = comment.getParentId() == null ? null : parentMap.get(comment.getParentId());
            vo.setParentContent(parent == null ? null : brief(parent.getContent(), 60));
            vo.setReplyCount(replyCountMap.getOrDefault(comment.getId(), 0));
            vo.setReportCount(reportCountMap.getOrDefault(comment.getId(), 0));
            vo.setCreateTime(formatTime(comment.getCreateTime()));
            vo.setUpdateTime(formatTime(comment.getUpdateTime()));
            result.add(vo);
        }
        return result;
    }

    private List<AdminCommentReportItemVO> buildReportList(List<CommentReport> reports) {
        if (CollectionUtils.isEmpty(reports)) {
            return Collections.emptyList();
        }
        Set<Long> commentIds = reports.stream().map(CommentReport::getCommentId).filter(Objects::nonNull).collect(Collectors.toSet());
        List<Comment> comments = commentIds.isEmpty() ? Collections.emptyList() : commentMapper.selectBatchIds(commentIds);
        Map<Long, Comment> commentMap = comments.stream().collect(Collectors.toMap(Comment::getId, Function.identity()));
        Set<Long> userIds = new HashSet<>();
        userIds.addAll(reports.stream().map(CommentReport::getReporterId).filter(Objects::nonNull).collect(Collectors.toSet()));
        userIds.addAll(reports.stream().map(CommentReport::getProcessedBy).filter(Objects::nonNull).collect(Collectors.toSet()));
        userIds.addAll(comments.stream().map(Comment::getUserId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, User> userMap = fetchUsers(userIds);

        List<AdminCommentReportItemVO> result = new ArrayList<>();
        for (CommentReport report : reports) {
            Comment comment = commentMap.get(report.getCommentId());
            AdminCommentReportItemVO vo = new AdminCommentReportItemVO();
            vo.setId(report.getId());
            vo.setCommentId(report.getCommentId());
            vo.setReporterId(report.getReporterId());
            vo.setReporterName(displayName(userMap.get(report.getReporterId())));
            vo.setReason(report.getReason());
            vo.setStatus(report.getStatus());
            vo.setCreateTime(formatTime(report.getCreateTime()));
            vo.setProcessedBy(report.getProcessedBy());
            vo.setProcessedByName(displayName(userMap.get(report.getProcessedBy())));
            vo.setProcessedTime(formatTime(report.getProcessedTime()));
            vo.setProcessRemark(report.getProcessRemark());
            if (comment != null) {
                vo.setCommentUserId(comment.getUserId());
                vo.setCommentUsername(displayName(userMap.get(comment.getUserId())));
                vo.setCommentStatus(comment.getStatus());
                vo.setTargetType(comment.getTargetType());
                vo.setTargetId(comment.getTargetId());
                vo.setTargetLabel(resolveTargetLabel(comment.getTargetType(), comment.getTargetId()));
                vo.setCommentContent(comment.getContent());
            }
            result.add(vo);
        }
        return result;
    }

    private Set<Long> filterCommentIds(AdminCommentReportQuery query) {
        boolean needFilter = query.getCommentUserId() != null || query.getTargetType() != null || StringUtils.hasText(query.getKeyword());
        if (!needFilter) {
            return null;
        }
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        if (query.getCommentUserId() != null) {
            wrapper.eq(Comment::getUserId, query.getCommentUserId());
        }
        if (query.getTargetType() != null) {
            wrapper.eq(Comment::getTargetType, query.getTargetType());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Comment::getContent, query.getKeyword().trim());
        }
        return commentMapper.selectList(wrapper).stream().map(Comment::getId).collect(Collectors.toSet());
    }

    private Map<Long, Integer> buildReplyCountMap(Set<Long> commentIds) {
        if (CollectionUtils.isEmpty(commentIds)) {
            return Collections.emptyMap();
        }
        Map<Long, Integer> result = new HashMap<>();
        List<Comment> replies = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .in(Comment::getParentId, commentIds)
                .eq(Comment::getIsDeleted, 0)
                .eq(Comment::getStatus, 0));
        for (Comment reply : replies) {
            if (reply.getParentId() == null) {
                continue;
            }
            result.merge(reply.getParentId(), 1, Integer::sum);
        }
        return result;
    }

    private Map<Long, Integer> buildReportCountMap(Set<Long> commentIds) {
        if (CollectionUtils.isEmpty(commentIds)) {
            return Collections.emptyMap();
        }
        Map<Long, Integer> result = new HashMap<>();
        List<CommentReport> reports = commentReportMapper.selectList(buildReportQueryWrapper()
                .in(CommentReport::getCommentId, commentIds));
        for (CommentReport report : reports) {
            if (report.getCommentId() == null) {
                continue;
            }
            result.merge(report.getCommentId(), 1, Integer::sum);
        }
        return result;
    }

    private Map<Long, User> fetchUsers(Collection<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        Set<Integer> ids = userIds.stream().filter(Objects::nonNull).map(Long::intValue).collect(Collectors.toSet());
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(user -> Long.valueOf(user.getUid()), Function.identity()));
    }

    private String displayName(User user) {
        if (user == null) {
            return "-";
        }
        if (StringUtils.hasText(user.getNickname())) {
            return user.getNickname();
        }
        if (StringUtils.hasText(user.getUsername())) {
            return user.getUsername();
        }
        return String.valueOf(user.getUid());
    }

    private String resolveTargetLabel(Integer targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return "-";
        }
        if (Objects.equals(targetType, CommentTargetType.ANIME.getCode())) {
            return resolveContentTitle(targetId, ContentType.ANIME.getCode(), "番剧");
        }
        if (Objects.equals(targetType, CommentTargetType.EPISODE.getCode())) {
            VideoEpisode episode = videoEpisodeMapper.selectById(targetId);
            if (episode != null) {
                return resolveEpisodeTargetLabel(episode);
            }
            return resolveLegacyEpisodeTargetLabel(targetId);
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC.getCode())) {
            return resolveContentTitle(targetId, ContentType.COMIC.getCode(), "漫画");
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC_CHAPTER.getCode())) {
            ComicChapter chapter = comicChapterMapper.selectById(targetId);
            if (chapter != null && chapter.getContentId() != null) {
                return resolveContentTitle(chapter.getContentId(), ContentType.COMIC.getCode(), "漫画章节");
            }
            return "漫画章节#" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL.getCode())) {
            return resolveContentTitle(targetId, ContentType.NOVEL.getCode(), "小说");
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL_CHAPTER.getCode())) {
            NovelChapter chapter = novelChapterMapper.selectById(targetId);
            if (chapter != null && chapter.getNovelId() != null) {
                return resolveContentTitle(chapter.getNovelId(), ContentType.NOVEL.getCode(), "小说章节");
            }
            return "小说章节#" + targetId;
        }
        if (Objects.equals(targetType, CommentTargetType.GAME.getCode())) {
            return resolveContentTitle(targetId, ContentType.GAME.getCode(), "游戏");
        }
        if (Objects.equals(targetType, CommentTargetType.GAME_NEWS.getCode())) {
            return resolveContentTitle(targetId, ContentType.GAME_NEWS.getCode(), "游戏资讯");
        }
        return "目标#" + targetId;
    }

    private String resolveContentTitle(Long targetId, Integer contentType, String fallbackPrefix) {
        String title = tryResolveContentTitle(targetId, contentType);
        if (StringUtils.hasText(title)) {
            return title;
        }
        return fallbackPrefix + "#" + targetId;
    }

    private String tryResolveContentTitle(Long targetId, Integer contentType) {
        Content content = contentMapper.selectById(targetId);
        if (content != null && Objects.equals(content.getContentType(), contentType) && StringUtils.hasText(content.getTitle())) {
            return content.getTitle();
        }
        if (Objects.equals(contentType, ContentType.ANIME.getCode())) {
            Anime anime = animeMapper.selectById(targetId);
            if (anime != null && StringUtils.hasText(anime.getTitleCn())) {
                return anime.getTitleCn();
            }
        }
        if (Objects.equals(contentType, ContentType.NOVEL.getCode())) {
            Novel novel = novelMapper.selectById(targetId);
            if (novel != null && StringUtils.hasText(novel.getTitle())) {
                return novel.getTitle();
            }
        }
        if (Objects.equals(contentType, ContentType.GAME.getCode())) {
            Game game = gameMapper.selectById(targetId);
            if (game != null && StringUtils.hasText(game.getTitle())) {
                return game.getTitle();
            }
        }
        return null;
    }

    private String resolveEpisodeTargetLabel(VideoEpisode episode) {
        String contentTitle = episode.getContentId() == null ? null
                : tryResolveContentTitle(episode.getContentId(), ContentType.ANIME.getCode());
        if (!StringUtils.hasText(contentTitle)) {
            contentTitle = "视频未知";
        }
        Integer epNo = episode.getEpNo();
        if (epNo == null || epNo <= 0) {
            epNo = extractEpisodeNoFromTitle(episode.getTitle());
        }
        if (epNo != null && epNo > 0) {
            return contentTitle + "_第" + epNo + "集";
        }
        return contentTitle + "_第?集";
    }

    private String resolveLegacyEpisodeTargetLabel(Long targetId) {
        String contentTitle = tryResolveContentTitle(targetId, ContentType.ANIME.getCode());
        if (!StringUtils.hasText(contentTitle)) {
            contentTitle = "视频未知";
        }
        return contentTitle + "_第?集";
    }

    private Integer extractEpisodeNoFromTitle(String title) {
        if (!StringUtils.hasText(title)) {
            return null;
        }
        int jiIndex = title.indexOf('集');
        if (jiIndex <= 0) {
            return null;
        }
        int end = jiIndex - 1;
        while (end >= 0 && !Character.isDigit(title.charAt(end))) {
            end--;
        }
        if (end < 0) {
            return null;
        }
        int start = end;
        while (start >= 0 && Character.isDigit(title.charAt(start))) {
            start--;
        }
        String digits = title.substring(start + 1, end + 1);
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void adjustContentCommentCount(Comment comment, boolean wasVisible, boolean nowVisible) {
        if (comment == null || wasVisible == nowVisible) {
            return;
        }
        TargetInfo targetInfo = resolveTargetInfo(comment.getTargetType(), comment.getTargetId());
        if (targetInfo == null || targetInfo.getContentId() == null) {
            return;
        }
        int delta = nowVisible ? 1 : -1;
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

    private void markReportsProcessedByComment(Long operatorId, Long commentId, String remark) {
        List<CommentReport> pendingReports = commentReportMapper.selectList(buildReportQueryWrapper()
                .eq(CommentReport::getCommentId, commentId)
                .eq(CommentReport::getStatus, 0));
        for (CommentReport report : pendingReports) {
            CommentReport update = new CommentReport();
            update.setId(report.getId());
            update.setStatus(1);
            applyReportProcessMetadata(update, operatorId, remark);
            commentReportMapper.updateById(update);
        }
    }

    private LambdaQueryWrapper<CommentReport> buildReportQueryWrapper() {
        LambdaQueryWrapper<CommentReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(
                CommentReport::getId,
                CommentReport::getCommentId,
                CommentReport::getReporterId,
                CommentReport::getReason,
                CommentReport::getStatus,
                CommentReport::getCreateTime);
        if (hasCommentReportProcessColumns()) {
            wrapper.select(
                    CommentReport::getId,
                    CommentReport::getCommentId,
                    CommentReport::getReporterId,
                    CommentReport::getReason,
                    CommentReport::getStatus,
                    CommentReport::getCreateTime,
                    CommentReport::getProcessedBy,
                    CommentReport::getProcessedTime,
                    CommentReport::getProcessRemark);
        }
        return wrapper;
    }

    private void applyReportProcessMetadata(CommentReport update, Long operatorId, String remark) {
        if (!hasCommentReportProcessColumns()) {
            return;
        }
        update.setProcessedBy(operatorId);
        update.setProcessedTime(LocalDateTime.now());
        update.setProcessRemark(remark);
    }

    private boolean hasCommentReportProcessColumns() {
        Boolean cached = commentReportProcessColumnsReady;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (commentReportProcessColumnsReady != null) {
                return commentReportProcessColumnsReady;
            }
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM information_schema.columns " +
                            "WHERE table_schema = DATABASE() AND table_name = 'comment_report' " +
                            "AND column_name IN ('processed_by', 'processed_time', 'process_remark')",
                    Integer.class);
            commentReportProcessColumnsReady = count != null && count >= 3;
            return commentReportProcessColumnsReady;
        }
    }

    private boolean isVisible(Comment comment) {
        return comment != null && Objects.equals(comment.getStatus(), 0) && !Objects.equals(comment.getIsDeleted(), 1);
    }

    private Comment requireComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在");
        }
        return comment;
    }

    private CommentReport requireReport(Long reportId) {
        CommentReport report = commentReportMapper.selectOne(buildReportQueryWrapper()
                .eq(CommentReport::getId, reportId)
                .last("LIMIT 1"));
        if (report == null) {
            throw new IllegalArgumentException("举报记录不存在");
        }
        return report;
    }

    private String brief(String content, int maxLen) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String trimmed = content.trim();
        if (trimmed.length() <= maxLen) {
            return trimmed;
        }
        return trimmed.substring(0, maxLen) + "...";
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? null : TIME_FORMATTER.format(time);
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private int normalizePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int normalizeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private String buildProcessRemark(String action, String remark) {
        String prefix;
        if (Objects.equals(action, "HIDE")) {
            prefix = "审核通过并隐藏评论";
        } else if (Objects.equals(action, "DELETE")) {
            prefix = "审核通过并删除评论";
        } else {
            prefix = "审核通过";
        }
        if (!StringUtils.hasText(remark)) {
            return prefix;
        }
        return prefix + "：" + remark.trim();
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
            return new TargetInfo(targetId, ContentType.ANIME.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.COMIC.getCode())) {
            return new TargetInfo(targetId, ContentType.COMIC.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.NOVEL.getCode())) {
            return new TargetInfo(targetId, ContentType.NOVEL.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.GAME.getCode())) {
            return new TargetInfo(targetId, ContentType.GAME.getCode());
        }
        if (Objects.equals(targetType, CommentTargetType.GAME_NEWS.getCode())) {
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


