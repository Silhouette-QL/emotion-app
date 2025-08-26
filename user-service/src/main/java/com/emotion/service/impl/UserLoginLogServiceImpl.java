package com.emotion.service.impl;

import com.emotion.service.UserLoginLogService;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.mapper.UserLoginLogMapper;
import com.emotion.domain.entity.UserLoginLog;

@Service
public class UserLoginLogServiceImpl extends ServiceImpl<UserLoginLogMapper, UserLoginLog> implements UserLoginLogService {

}
