package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("video_episode")
public class VideoEpisode {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("content_id")
    private Long contentId;

    @TableField("ep_no")
    private Integer epNo;

    private String title;

    @TableField("duration_seconds")
    private Integer durationSeconds;

    @TableField("publish_time")
    private LocalDateTime publishTime;

    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;

    @TableField("scheduled_publish_time")
    private LocalDateTime scheduledPublishTime;

    @TableField("notified")
    private Integer notified;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getContentId() {
        return contentId;
    }

    public void setContentId(Long contentId) {
        this.contentId = contentId;
    }

    public Integer getEpNo() {
        return epNo;
    }

    public void setEpNo(Integer epNo) {
        this.epNo = epNo;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    /** 与 scheduledPublishTime 同义，兼容定时任务等对 getScheduledPublishAt 的调用 */
    public LocalDateTime getScheduledPublishAt() {
        return scheduledPublishTime;
    }

    /** 与 scheduledPublishTime 同义 */
    public void setScheduledPublishAt(LocalDateTime scheduledPublishAt) {
        this.scheduledPublishTime = scheduledPublishAt;
    }
}
