package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评论点赞记录表
 */
@Schema(description="评论点赞记录表")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "comment_like")
public class CommentLike implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description="")
    private Long id;

    /**
     * 评论ID
     */
    @TableField(value = "comment_id")
    @Schema(description="评论ID")
    private Long commentId;

    /**
     * 点赞用户ID
     */
    @TableField(value = "user_id")
    @Schema(description="点赞用户ID")
    private Long userId;

    /**
     * 是否取消（0-有效，1-已取消）
     */
    @TableField(value = "is_cancel")
    @Schema(description="是否取消（0-有效，1-已取消）")
    private Byte isCancel;

    @TableField(value = "created_at")
    @Schema(description="")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    @Schema(description="")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    @Serial
    private static final long serialVersionUID = 1L;
}