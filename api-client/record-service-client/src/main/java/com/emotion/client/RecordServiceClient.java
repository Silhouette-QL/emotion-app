package com.emotion.client;

import com.emotion.rest.RestResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient(value = "record-service", path = "/emotion")
public interface RecordServiceClient {

    @GetMapping("/queryRecordIds")
    RestResponse<Long> queryRecordIds(@RequestParam(value = "userId") Long userId);

}
