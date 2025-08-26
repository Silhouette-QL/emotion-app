package com.emotion.service;

import com.emotion.domain.vo.UploadResultVO;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    UploadResultVO upload(MultipartFile file);
}
