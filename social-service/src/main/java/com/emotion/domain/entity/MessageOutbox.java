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
 * 本地消息表（Outbox Pattern）
 */
@Schema(description="本地消息表（Outbox Pattern）")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "message_outbox")
public class MessageOutbox implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description="主键ID")
    private Long id;

    /**
     * 消息类型（如 FOLLOW, UNFOLLOW, LIKE, COMMENT 等）
     */
    @TableField(value = "message_type")
    @Schema(description="消息类型（如 FOLLOW, UNFOLLOW, LIKE, COMMENT 等）")
    private String messageType;

    /**
     * 业务数据主键ID，如 follow 表的 ID
     */
    @TableField(value = "biz_id")
    @Schema(description="业务数据主键ID，如 follow 表的 ID")
    private Long bizId;

    /**
     * 消息内容（JSON 字符串）
     */
    @TableField(value = "payload")
    @Schema(description="消息内容（JSON 字符串）")
    private String payload;

    /**
     * 状态（0-待发送，1-已发送，2-发送失败）
     */
    @TableField(value = "`status`")
    @Schema(description="状态（0-待发送，1-已发送，2-发送失败）")
    private Byte status;

    /**
     * 重试次数
     */
    @TableField(value = "retry_count")
    @Schema(description="重试次数")
    private Integer retryCount;

    /**
     * 下次重试时间
     */
    @TableField(value = "next_retry_time")
    @Schema(description="下次重试时间")
    private LocalDateTime nextRetryTime;

    /**
     * 创建时间
     */
    @TableField(value = "created_at")
    @Schema(description="创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at")
    @Schema(description="更新时间")
    private LocalDateTime updatedAt;
}