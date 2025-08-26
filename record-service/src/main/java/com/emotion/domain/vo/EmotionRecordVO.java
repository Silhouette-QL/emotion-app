package com.emotion.domain.vo;

import com.emotion.domain.ref.FileRef;
import com.emotion.domain.ref.UserSimpleRef;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class EmotionRecordVO implements Serializable {


    @Serial
    private static final long serialVersionUID = 6678762335564827677L;

    private Long id;

    private Integer emotionType;

    private String content;

    private List<FileRef> fileList;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8", locale = "zh")
    private LocalDate recordDate;

    @JsonFormat(pattern = "yyyy-MM-dd:HH:mm:ss", timezone = "GMT+8", locale = "zh")
    private LocalDateTime createdAt;

    private Boolean hasLiked; // 当前用户是否已经点赞

    private Long likeCount; // 当前记录点赞数

    private Long commentCount; // 当前记录评论数

    private UserSimpleRef userSimpleRef;
}
