package com.emotion.domain.document;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Data
@Document(indexName = "test_index")
public class TestEntity {
    @Id
    private String id;

    private String name;
}
