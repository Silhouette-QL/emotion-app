package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频点赞记录表
 */
@Schema(description="视频点赞记录表")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "record_like")
public class RecordLike implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description="")
    private Long id;

    /**
     * 点赞用户ID
     */
    @TableField(value = "user_id")
    @Schema(description="点赞用户ID")
    private Long userId;

    /**
     * 情绪记录ID
     */
    @TableField(value = "record_id")
    @Schema(description="情绪记录ID")
    private Long recordId;

    /**
     * 是否取消点赞（0-有效，1-已取消）
     */
    @TableField(value = "is_cancel")
    @Schema(description="是否取消点赞（0-有效，1-已取消）")
    private Byte isCancel;

    @TableField(value = "created_at")
    @Schema(description="")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    @Schema(description="")
    private LocalDateTime updatedAt;

    @Serial
    private static final long serialVersionUID = 1L;
}