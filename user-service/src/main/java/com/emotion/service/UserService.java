package com.emotion.service;

import com.emotion.domain.dto.BindThirdDTO;
import com.emotion.domain.dto.LoginDTO;
import com.emotion.domain.dto.UpdateInfoDTO;
import com.emotion.domain.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;

import com.emotion.domain.event.FollowEvent;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.LoginByThirdVO;
import com.emotion.domain.vo.UserInfoVO;
import com.emotion.domain.vo.UserProfileVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

public interface UserService extends IService<User>{


    String loginByCode(LoginDTO.LoginByCodeDTO dto, HttpServletRequest request);

    void logout(HttpServletRequest request);

    String loginByPassword(LoginDTO.LoginByPasswordDTO dto, HttpServletRequest request);

    // 第三方登录，目前基于微信登录
    LoginByThirdVO loginByThirdParty(LoginDTO.ThirdLoginDTO dto, HttpServletRequest request);

    String bindPhoneByThird(BindThirdDTO dto, HttpServletRequest request);

    UserInfoVO getUserInfo();

    void updateInfo(UpdateInfoDTO dto);

    Boolean checkUserExist(Long userId);

    // 更新当前用户以及被关注或取关用户的粉丝数以及关注数
    void updateFollowCount(FollowEvent event);

    UserProfileVO getUserInfoById(Long id);

    Map<Long, UserSimpleRef> getSimpleInfo(List<Long> ids);
}
