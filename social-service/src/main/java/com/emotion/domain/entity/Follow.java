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

/**
 * 用户关注关系表
 */
@Schema(description = "用户关注关系表")
@Data
@AllArgsConstructor
@TableName(value = "follow")
public class Follow implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 主动关注者ID
     */
    @TableField(value = "user_id")
    @Schema(description = "主动关注者ID")
    private Long userId;

    /**
     * 被关注者ID
     */
    @TableField(value = "follow_user_id")
    @Schema(description = "被关注者ID")
    private Long followUserId;

    /**
     * 是否取消关注（0-正常，1-已取消）
     */
    @TableField(value = "is_cancel")
    @Schema(description = "是否取消关注（0-正常，1-已取消）")
    private Byte isCancel;

    @TableField(value = "created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;

    public Follow(Long id) {
        this.id = id;
    }

    public Follow() {
        this.isCancel = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

}