package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.EmotionRecord;
import com.emotion.domain.vo.EmotionDailyStatVO;
import com.emotion.domain.vo.EmotionTrendVO;
import com.emotion.query.EmotionQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EmotionRecordMapper extends BaseMapper<EmotionRecord> {
    List<EmotionRecord> findList(@Param("userId") Long userId, @Param("qc") EmotionQueryCondition qc);

    List<EmotionRecord> findByDate(@Param("userId") Long userId, @Param("date") String date);

    List<EmotionDailyStatVO> getDailyStat(@Param("userId") Long userId, @Param("yearMonth") String yearMonth);

    List<EmotionTrendVO> getTrendMonth(@Param("userId") Long userId);

    void updateLikeCount(@Param("change") Integer change, @Param("recordId") Long recordId);

    void incrLikeCount(@Param("recordId") Long recordId, @Param("likeCount") int likeCount);

    Long selectTotalLikeCountByIds(@Param("ids") List<Long> ids);

    void updateLikeCountById(@Param("recordId") Long recordId, @Param("likeCount") Long likeCount);

    void updateCommentCount(@Param("recordId") Long recordId);

    // Feed流相关查询方法
    /**
     * 查询关注用户的记录ID列表（用于Feed流）
     */
    List<Long> getFollowUserRecordIds(@Param("userId") Long userId, @Param("lastRecordId") Long lastRecordId, @Param("limit") Integer limit);

    /**
     * 查询推荐记录ID列表（基于热度排序）
     */
    List<Long> getRecommendRecordIds(@Param("userId") Long userId, @Param("lastRecordId") Long lastRecordId, @Param("limit") Integer limit);

    /**
     * 批量查询记录详情（用于Feed流）
     */
    List<EmotionRecord> batchSelectByIds(@Param("recordIds") List<Long> recordIds);

    /**
     * 查询最近48小时的记录（用于热榜计算）
     */
    List<EmotionRecord> getRecentRecordsForHotRank(@Param("hours") Integer hours, @Param("limit") Integer limit);

    /**
     * 按热度分数查询记录（兜底查询）
     */
    List<EmotionRecord> getRecordsByHotScore(@Param("limit") Integer limit);
}
