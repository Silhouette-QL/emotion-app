package com.emotion.domain.document;

import com.emotion.domain.ref.UserSimpleRef;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;


@Data
@Document(indexName = "user_record")
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RecordDocument {

    @Id // 用作ES的_id，建议使用String，兼容性最好
    private String recordId;

    // 枚举值，聚合比较友好
    @Field(type = FieldType.Integer)
    private Integer emotionType;

    @MultiField(
            mainField = @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart"),
            otherFields = {@InnerField(suffix = "keyword", type = FieldType.Keyword)}
    )
    private String content;

    @Field(type = FieldType.Long)
    private Long createAt;

    @Field(type = FieldType.Double)
    private Double score;

    @Field(type = FieldType.Object)
    private UserSimpleRef userSimpleRef;

}
