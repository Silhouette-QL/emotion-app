package com.emotion.domain.vo;

import lombok.Data;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;


@Data
public class HotelVO {

    private String id;

    private String name;

    private String address;

    private Integer price;

    private Integer score;

    private String brand;

    private String city;

    private String starName;

    private String business;

    private GeoPoint location;

    private String pic;

    private Object distance;  // 距离显示

    private Boolean isAD;  // 是否广告位标记

}
