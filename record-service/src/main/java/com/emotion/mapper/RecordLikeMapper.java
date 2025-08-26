package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.RecordLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Mapper
public interface RecordLikeMapper extends BaseMapper<RecordLike> {
    void batchUpdateIsCancel(@Param("recordId") Long recordId, @Param("needRecover") Set<Long> needRecover, @Param("isCancel") byte isCancel, @Param("now") LocalDateTime now);

    void batchInsert(@Param("list") List<RecordLike> list);
}