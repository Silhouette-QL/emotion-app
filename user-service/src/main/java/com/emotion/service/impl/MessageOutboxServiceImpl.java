package com.emotion.service.impl;

import com.emotion.service.MessageOutboxService;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.mapper.MessageOutboxMapper;

@Service
public class MessageOutboxServiceImpl extends ServiceImpl<MessageOutboxMapper, MessageOutbox> implements MessageOutboxService {

}
