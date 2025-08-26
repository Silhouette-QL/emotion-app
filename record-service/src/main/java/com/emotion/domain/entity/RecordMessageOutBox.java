package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.emotion.domain.support.RecordPayload;
import com.emotion.handler.JacksonTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消息表，用于保证 MQ 消息可靠投递
 */
@Schema(description = "消息表，用于保证 MQ 消息可靠投递")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "record_message_outbox")
public class RecordMessageOutBox implements Serializable {
    /**
     * 主键 ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "主键 ID")
    private Long id;

    /**
     * RocketMQ 主题
     */
    @TableField(value = "topic")
    @Schema(description = "RocketMQ 主题")
    private String topic;

    /**
     * 消息内容 JSON
     */
    @TableField(value = "payload", typeHandler = JacksonTypeHandler.class)
    @Schema(description = "消息内容 JSON")
    private RecordPayload payload;

    /**
     * 消息状态：0=待发送，1=已发送，2=发送失败
     */
    @TableField(value = "`status`")
    @Schema(description = "消息状态：0=待发送，1=已发送，2=发送失败")
    private Byte status;

    /**
     * 发送重试次数
     */
    @TableField(value = "try_count")
    @Schema(description = "发送重试次数")
    private Integer tryCount;

    /**
     * 消息创建时间
     */
    @TableField(value = "created_at")
    @Schema(description = "消息创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 记录Id
     */
    @TableField(value = "record_id")
    @Schema(description = "业务记录Id")
    private Long recordId;

    @Serial
    private static final long serialVersionUID = 1L;
}