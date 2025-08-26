package com.emotion.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "hotel")
public class Hotel implements Serializable {
    /**
     * 酒店id
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description="酒店id")
    private Long id;

    /**
     * 酒店名称
     */
    @TableField(value = "`name`")
    @Schema(description="酒店名称")
    private String name;

    /**
     * 酒店地址
     */
    @TableField(value = "address")
    @Schema(description="酒店地址")
    private String address;

    /**
     * 酒店价格
     */
    @TableField(value = "price")
    @Schema(description="酒店价格")
    private Integer price;

    /**
     * 酒店评分
     */
    @TableField(value = "score")
    @Schema(description="酒店评分")
    private Integer score;

    /**
     * 酒店品牌
     */
    @TableField(value = "brand")
    @Schema(description="酒店品牌")
    private String brand;

    /**
     * 所在城市
     */
    @TableField(value = "city")
    @Schema(description="所在城市")
    private String city;

    /**
     * 酒店星级，1星到5星，1钻到5钻
     */
    @TableField(value = "star_name")
    @Schema(description="酒店星级，1星到5星，1钻到5钻")
    private String starName;

    /**
     * 商圈
     */
    @TableField(value = "business")
    @Schema(description="商圈")
    private String business;

    /**
     * 纬度
     */
    @TableField(value = "latitude")
    @Schema(description="纬度")
    private String latitude;

    /**
     * 经度
     */
    @TableField(value = "longitude")
    @Schema(description="经度")
    private String longitude;

    /**
     * 酒店图片
     */
    @TableField(value = "pic")
    @Schema(description="酒店图片")
    private String pic;

    @Serial
    private static final long serialVersionUID = 1L;
}