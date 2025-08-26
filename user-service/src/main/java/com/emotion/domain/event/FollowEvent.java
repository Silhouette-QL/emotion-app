package com.emotion.domain.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FollowEvent {

    private Long currentUserId;

    private Long targetUserId;

    private Integer operationType;
}
