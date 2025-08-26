package com.emotion.domain.ref;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSimpleRef {

    private Long userId;

    private String nickName;

    private String avatarUrl;

    public UserSimpleRef(Long userId) {
        this.userId = userId;
    }
}
