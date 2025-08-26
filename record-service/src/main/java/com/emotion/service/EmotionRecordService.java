package com.emotion.service;

import com.emotion.domain.dto.EmotionDTO;
import com.emotion.domain.entity.EmotionRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.vo.EmotionDailyStatVO;
import com.emotion.domain.vo.EmotionRecordVO;
import com.emotion.domain.vo.EmotionTrendVO;
import com.emotion.page.EmotionPage;
import com.emotion.query.EmotionQueryCondition;
import com.emotion.task.HotRankDTO;

import java.util.List;

public interface EmotionRecordService extends IService<EmotionRecord> {


    EmotionRecordVO emotionCreate(EmotionDTO.EmotionRecordCreateDTO dto);

    EmotionPage<EmotionRecordVO> pageQuery(EmotionQueryCondition qc);

    List<EmotionRecordVO> getRecordByDate(String date);

    List<EmotionDailyStatVO> getDailyStat(String yearMonth);

    List<EmotionTrendVO> getTrendMonth();

    Long queryRecordIds(Long userId);

    void updateLikeCount(Integer change, Long recordId);

    void updateCommentCount(Long recordId);

    EmotionPage<EmotionRecordVO> myLike(Integer pageNum, Integer pageSize);

    // Feed流相关方法

    /**
     * 获取关注用户的动态Feed流（游标分页）
     */
    EmotionPage<EmotionRecordVO> getFollowFeed(Long lastRecordId, Integer pageSize);

    /**
     * 获取推荐Feed流（游标分页）
     */
    EmotionPage<EmotionRecordVO> getRecommendFeed(Long lastRecordId, Integer pageSize);


    EmotionPage<EmotionRecordVO> getHotRank(HotRankDTO hotRankDTO);

    void emotionDelete(Long recordId);
}
