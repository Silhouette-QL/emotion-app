package com.emotion.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
@Schema(description = "上传结果VO")
@AllArgsConstructor
public class UploadResultVO implements Serializable {


    @Serial
    private static final long serialVersionUID = 8257448312881001458L;

    private String fileUrl;

    private String fileType;

    private String originalFileName;
}
