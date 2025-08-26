package com.emotion.page;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmotionPage<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    // 当前页
    protected long pageNum = 1L;

    // 每页显示条数
    protected long pageSize = 10L;

    // 内容
    protected List<T> records = new ArrayList<>();

    // 总记录数
    protected long total = 0L;
}
