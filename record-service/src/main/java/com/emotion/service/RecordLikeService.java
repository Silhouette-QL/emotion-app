package com.emotion.service;

import com.emotion.domain.entity.RecordLike;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.LikeResultVO;
import com.emotion.page.EmotionPage;

public interface RecordLikeService extends IService<RecordLike>{


    void likesByDB(Long recordId);

    // 基于redis来实现点赞处理，同时采用定时任务将点赞数据入库
    LikeResultVO likeOrCancel(Long recordId);

    EmotionPage<UserSimpleRef> getLikedUsers(Long recordId, Integer pageNum, Integer pageSize);
}
