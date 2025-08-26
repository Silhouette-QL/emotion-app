package com.emotion.service.impl;

import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.util.List;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.mapper.MessageOutboxMapper;
import com.emotion.service.MessageOutboxService;
@Service
public class MessageOutboxServiceImpl extends ServiceImpl<MessageOutboxMapper, MessageOutbox> implements MessageOutboxService{

    @Resource
    private MessageOutboxMapper baseMapper;

    @Override
    public void batchInsert(List<MessageOutbox> msgToSave) {
        baseMapper.batchInsert(msgToSave);
    }
}
