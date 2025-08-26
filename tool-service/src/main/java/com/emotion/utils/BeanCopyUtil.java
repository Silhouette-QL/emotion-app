package com.emotion.utils;

import org.springframework.beans.BeanUtils;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class BeanCopyUtil {

    public static <S, T> T copy(S source, Class<T> targetClass) {
        if (Objects.isNull(source)) return null;
        try {
            T target = targetClass.getDeclaredConstructor().newInstance();
            BeanUtils.copyProperties(source, target);
            return target;
        } catch (Exception e) {
            throw new RuntimeException("Bean拷贝失败", e);
        }
    }

    public static <S, T> List<T> copyList(List<S> sourceList, Class<T> targetClass) {
        if (Objects.isNull(sourceList) || sourceList.isEmpty()) return null;
        return sourceList
                .stream()
                .map(x -> copy(x, targetClass))
                .collect(Collectors.toList());
    }
}
