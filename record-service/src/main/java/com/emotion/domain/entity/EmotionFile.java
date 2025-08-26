package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 情绪记录附件表
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "emotion_file")
public class EmotionFile implements Serializable {

    @Serial
    private static final long serialVersionUID = 2505675960988779847L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 对应情绪记录ID
     */
    @TableField(value = "record_id")
    private Long recordId;

    /**
     * 文件URL
     */
    @TableField(value = "file_url")
    private String fileUrl;

    /**
     * 文件类型（image/audio/video）
     */
    @TableField(value = "file_type")
    private String fileType;

    /**
     * 原始文件名
     */
    @TableField(value = "original_name")
    private String originalName;

    /**
     * 文件大小（字节）
     */
    @TableField(value = "file_size")
    private Long fileSize;

    /**
     * 上传时间
     */
    @TableField(value = "created_at")
    private Date createdAt;
}