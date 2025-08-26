package com.emotion.domain.vo;

import lombok.Data;

@Data
public class TrendVO {
   private String date;   

   private Long count;

   private Double avgScore;
}
