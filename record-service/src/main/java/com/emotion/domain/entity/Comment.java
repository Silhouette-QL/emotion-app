package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 记录评论表（支持多级回复）
 */
@Schema(description = "记录评论表（支持多级回复）")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`comment`")
public class Comment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 评论ID（雪花算法生成）
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "评论ID（雪花算法生成）")
    private Long id;

    /**
     * 关联情绪记录ID
     */
    @TableField(value = "record_id")
    @Schema(description = "关联情绪记录ID")
    private Long recordId;

    /**
     * 评论用户ID
     */
    @TableField(value = "user_id")
    @Schema(description = "评论用户ID")
    private Long userId;

    /**
     * 父评论ID（0表示一级评论，非0表示回复）
     */
    @TableField(value = "parent_id")
    @Schema(description = "父评论ID（0表示一级评论，非0表示回复）")
    private Long parentId;

    /**
     * 根评论ID（用于多级回复时定位顶级评论）
     */
    @TableField(value = "root_id")
    @Schema(description = "根评论ID（用于多级回复时定位顶级评论）")
    private Long rootId;

    /**
     * 评论内容
     */
    @TableField(value = "content")
    @Schema(description = "评论内容")
    private String content;

    /**
     * 点赞数
     */
    @TableField(value = "like_count")
    @Schema(description = "点赞数")
    private Integer likeCount;

    /**
     * 回复数
     */
    @TableField(value = "reply_count")
    @Schema(description = "回复数")
    private Integer replyCount;

    /**
     * 是否置顶（0-否，1-是）
     */
    @TableField(value = "is_top")
    @Schema(description = "是否置顶（0-否，1-是）")
    private Byte isTop;

    /**
     * 是否可见（0-删除/隐藏，1-正常）
     */
    @TableField(value = "is_visible")
    @Schema(description = "是否可见（0-删除/隐藏，1-正常）")
    private Byte isVisible;

    /**
     * 审核状态（0-待审核，1-通过，2-驳回）
     */
    @TableField(value = "review_status")
    @Schema(description = "审核状态（0-待审核，1-通过，2-驳回）")
    private Byte reviewStatus;

    /**
     * 创建时间
     */
    @TableField(value = "created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 层级（1=一级评论，2=子回复）
     */
    private Integer level;

}