package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.cglib.core.Local;

/**
 * 本地消息表（Outbox Pattern）
 */
@Schema(description="本地消息表（Outbox Pattern）")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "message_outbox")
public class MessageOutbox implements Serializable {
    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description="主键ID")
    private Long id;

    /**
     * 消息类型（如修改个人信息等）
     */
    @TableField(value = "message_type")
    @Schema(description="消息类型（如修改个人信息等）")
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
     * 创建时间
     */
    @TableField(value = "created_at")
    @Schema(description="创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at")
    @Schema(description="更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    private static final long serialVersionUID = 1L;
}