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
 * 第三方账号绑定表
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "user_third_account")
public class UserThirdAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 1369925876855953328L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联user表
     */
    @TableField(value = "user_id")
    private Long userId;

    /**
     * 第三方类型（wechat/qq/apple等）
     */
    @TableField(value = "third_type")
    private String thirdType;

    /**
     * 第三方平台唯一ID
     */
    @TableField(value = "third_uid")
    private String thirdUid;

    /**
     * 第三方昵称
     */
    @TableField(value = "third_nick")
    private String thirdNick;

    /**
     * 第三方头像
     */
    @TableField(value = "third_avatar")
    private String thirdAvatar;

    /**
     * 绑定时间
     */
    @TableField(value = "bind_time")
    private Date bindTime;

    /**
     * 逻辑删除（0否 1是）
     */
    @TableField(value = "is_deleted")
    private Byte isDeleted;
}