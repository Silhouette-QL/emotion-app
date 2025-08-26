package com.emotion.service;

import com.emotion.domain.entity.MessageOutbox;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface MessageOutboxService extends IService<MessageOutbox>{


    void batchInsert(List<MessageOutbox> msgToSave);
}
