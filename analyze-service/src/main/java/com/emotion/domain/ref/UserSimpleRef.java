package com.emotion.domain.ref;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@NoArgsConstructor
public class UserSimpleRef {

    @Field(type = FieldType.Long)
    private Long userId;

    @Field(type = FieldType.Keyword)
    private String nickName;

    @Field(type = FieldType.Keyword, index = false)
    private String avatarUrl;

}
