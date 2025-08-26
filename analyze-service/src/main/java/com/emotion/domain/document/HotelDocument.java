package com.emotion.domain.document;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.GeoPointField;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;

import java.util.ArrayList;
import java.util.List;

@Document(indexName = "hotel")
@Data
public class HotelDocument {

    @Id
    @Field(type = FieldType.Keyword)
    private String id;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", copyTo = "all")
    private String name;

    @Field(type = FieldType.Keyword)
    private String address;

    @Field(type = FieldType.Integer)
    private Integer price;

    @Field(type = FieldType.Integer)
    private Integer score;

    @Field(type = FieldType.Keyword, copyTo = "all")
    private String brand;

    @Field(type = FieldType.Keyword)
    private String city;

    @Field(type = FieldType.Keyword)
    private String starName;

    @Field(type = FieldType.Keyword)
    private String business;

    @GeoPointField
    private GeoPoint location;

    @Field(type = FieldType.Keyword, index = false)
    private String pic;

//    @Field(type = FieldType.Boolean, index = false)
//    private Boolean isAD;  标记是否广告位

    private List<String> suggestions = new ArrayList<>();

}
