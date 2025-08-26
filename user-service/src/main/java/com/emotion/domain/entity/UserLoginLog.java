package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户登录日志表
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "user_login_log")
public class UserLoginLog implements Serializable {


    private static final long serialVersionUID = 3870521851051019682L;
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
     * 登录时间
     */
    @TableField(value = "login_time")
    private Date loginTime;

    /**
     * 登录方式（PASSWORD/PHONE/WECHAT/APPLE等）
     */
    @TableField(value = "login_type")
    private String loginType;

    /**
     * 登录IP
     */
    @TableField(value = "login_ip")
    private String loginIp;

    /**
     * 登录设备/UA
     */
    @TableField(value = "login_device")
    private String loginDevice;

    /**
     * 登录状态（1成功 0失败）
     */
    @TableField(value = "`status`")
    private Byte status;
}