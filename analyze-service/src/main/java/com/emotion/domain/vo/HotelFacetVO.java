package com.emotion.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(name = "酒店筛选条件VO")
public class HotelFacetVO {
    private List<String> cities = new ArrayList<>(); // 城市名称聚合结果

    private List<String> starNames = new ArrayList<>(); // 星级标签聚合结果

    private List<String> brands = new ArrayList<>(); // 品牌名称聚合结果
}
