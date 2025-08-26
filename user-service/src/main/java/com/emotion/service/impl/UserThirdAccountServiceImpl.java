package com.emotion.service.impl;

import com.emotion.service.UserThirdAccountService;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.UserThirdAccount;
import com.emotion.mapper.UserThirdAccountMapper;

@Service
public class UserThirdAccountServiceImpl extends ServiceImpl<UserThirdAccountMapper, UserThirdAccount> implements UserThirdAccountService {

}
