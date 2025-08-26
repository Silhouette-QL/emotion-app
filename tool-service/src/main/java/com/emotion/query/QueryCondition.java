package com.emotion.query;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class QueryCondition implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer pageNum = 1;

    private Integer pageSize = 10;


}
