package com.emotion.domain.dto;

import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
public class SearchDTO extends BaseDTO{

    private String searchVal;

    private String city;

    private String starName;

    private String brand;

    private Integer priceType; // 价格类型 1:100以下，2:100-300，3:300-600， 4：600-1500,5 1500以上

    private String sortField;
}
