package com.emotion.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FollowSyncDTO {

    private Long currentUserId;

    private Long targetUserId;

    private String isCancel;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;


    @Data
    @AllArgsConstructor
    public static class FollowQuery {
        private Long currentUserId;

        private Long followUserId;
    }
}
