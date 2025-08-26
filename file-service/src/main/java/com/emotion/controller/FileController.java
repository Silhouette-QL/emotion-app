package com.emotion.controller;

import com.emotion.domain.vo.UploadResultVO;
import com.emotion.rest.RestResponse;
import com.emotion.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Tag(name = "文件上传")
@RequiredArgsConstructor
@RequestMapping("/file")
public class FileController {

    private final FileService fileService;

    @Operation(description = "/文件上传")
    @PostMapping(value = "/upload")
    public RestResponse<UploadResultVO> upload(@RequestPart MultipartFile file) {
        return RestResponse.success(fileService.upload(file));
    }
}
