package com.emotion.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.StrUtil;
import com.emotion.context.UserContext;
import com.emotion.domain.vo.UploadResultVO;
import com.emotion.exception.RestException;
import com.emotion.properties.MinioProperties;
import com.emotion.service.FileService;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final MinioProperties minioProperties;

    private final MinioClient minioClient;

    @Override
    public UploadResultVO upload(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RestException("文件不能为空");
        }

        String contentType = file.getContentType();
        String fileTypeDir;
        // 判断文件类型
        if (StrUtil.isBlank(contentType)) {
            throw new RestException("无法识别文件类型");
        } else if (contentType.startsWith("image/")) {
            fileTypeDir = "image";
        } else if (contentType.startsWith("audio/")) {
            fileTypeDir = "audio";
        } else if (contentType.startsWith("video/")) {
            fileTypeDir = "video";
        } else {
            throw new RestException("不支持的文件类型：" + contentType);
        }

        Long userId = UserContext.getUserId();
        String originalFilename = file.getOriginalFilename();
        // 提取文件扩展名如image.jpg，返回为jpg
        String ext = FileUtil.extName(originalFilename);
        String filename = UUID.randomUUID(true) + "." + ext;
        String objectName = String.format("user/%d/%s/%s", userId, fileTypeDir, filename);

        try {
            // 检查桶是否存在
            String bucketName = minioProperties.getBucketName();
            boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            }

            // 上传文件
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioProperties.getBucketName())
                    .object(objectName)
                    .contentType(contentType)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build());

            String fileUrl = String.format("/%s/%s", bucketName, objectName); // 如果有CDN可替换为公网URL

            return new UploadResultVO(fileUrl, fileTypeDir, originalFilename);

        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new RestException("上传失败：" + e.getMessage());
        }

    }
}
