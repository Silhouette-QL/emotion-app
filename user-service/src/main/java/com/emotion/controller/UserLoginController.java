package com.emotion.controller;

import com.emotion.domain.dto.BindThirdDTO;
import com.emotion.domain.dto.LoginDTO;
import com.emotion.domain.vo.LoginByThirdVO;
import com.emotion.rest.RestResponse;
import com.emotion.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "用户登录")
@RequestMapping("/user")
public class UserLoginController {

    private static final Logger log = LoggerFactory.getLogger(UserLoginController.class);

    @PostConstruct
    public void init() {
        System.out.println("user-service已经加载，端口：" + 8081);
    }

    @Resource
    private UserService userService;


    @Operation(summary = "手机验证码登录")
    @PostMapping("/login/byVerifyCode")
    public RestResponse<String> loginByCode(@Validated @RequestBody LoginDTO.LoginByCodeDTO dto, HttpServletRequest request) {
        return RestResponse.success(userService.loginByCode(dto, request));
    }

    @Operation(summary = "手机密码登录")
    @PostMapping("/login/byPassword")
    public RestResponse<String> loginByPassword(@Validated @RequestBody LoginDTO.LoginByPasswordDTO dto, HttpServletRequest request) {
        log.info("请求进来了");
        return RestResponse.success(userService.loginByPassword(dto,request));
    }

    @Operation(summary = "第三方登录")
    @PostMapping("/login/byThirdPary")
    public RestResponse<LoginByThirdVO> loginByThirdParty(@Validated @RequestBody LoginDTO.ThirdLoginDTO dto, HttpServletRequest request) {
        return RestResponse.success(userService.loginByThirdParty(dto, request));
    }

    @Operation(summary = "首次第三方登录需绑定手机号")
    @PostMapping("/bindPhoneByThird")
    public RestResponse<String> bindPhoneByThird(@Validated @RequestBody BindThirdDTO dto, HttpServletRequest request) {
        return RestResponse.success(userService.bindPhoneByThird(dto, request));
    }


    @PostMapping("/logout")
    @Operation(summary = "登出")
    public RestResponse<Void> logout(HttpServletRequest request) {
        userService.logout(request);
        return RestResponse.success();
    }
}
