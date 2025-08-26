package com.emotion.helper;


import com.emotion.page.EmotionPage;
import com.github.pagehelper.PageInfo;

public class EmotionPageHelper {

    public EmotionPageHelper() {
    }

    public static <T> EmotionPage<T> of(PageInfo<T> info) {
        EmotionPage<T> result = new EmotionPage<>();
        result.setRecords(info.getList());
        result.setTotal(info.getTotal());
        result.setPageNum((long) info.getPageNum());
        result.setPageSize((long) info.getPageSize());
        return result;
    }
}
