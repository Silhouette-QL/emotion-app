package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 情绪记录表
 */
@Data
@NoArgsConstructor
@TableName(value = "emotion_record")
public class EmotionRecord implements Serializable {


    @Serial
    private static final long serialVersionUID = 2251600537742363625L;
    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField(value = "user_id")
    private Long userId;

    /**
     * 情绪类型（如：开心、难过、焦虑）
     */
    @TableField(value = "emotion_type")
    private Integer emotionType;

    /**
     * 文字内容（可为空）
     */
    @TableField(value = "content")
    private String content;

    /**
     * 记录日期（按天维度）
     */
    @TableField(value = "record_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8", locale = "zh")
    private LocalDate recordDate;

    /**
     * 创建时间
     */
    @TableField(value = "created_at")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8", locale = "zh")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8", locale = "zh")
    private LocalDateTime updatedAt;

    /**
     * 评论数
     */
    @TableField(value = "comment_count")
    private Long commentCount;

    /**
     * 当前记录点赞数
     */
    @TableField(value = "like_count")
    private Long likeCount;

    /**
     * 是否可见
     */
    @TableField(value = "is_visible")
    private Byte isVisible;

    public EmotionRecord(Long id) {
        this.id = id;
        this.recordDate = LocalDate.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.commentCount = 0L;
        this.likeCount = 0L;
        this.isVisible = 1;
    }
}