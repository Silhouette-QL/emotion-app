package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.RecordMessageOutBox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RecordMessageOutBoxMapper extends BaseMapper<RecordMessageOutBox> {
    int markSending(@Param("id") Long id,
                    @Param("expected") Byte expected,
                    @Param("sending") Byte sending);

    void markSent(@Param("id") Long id, @Param("expected") byte expected);

    void onSendFailed(@Param("id") Long id, @Param("expected") byte expected, @Param("maxRetry") int maxRetry);
}
