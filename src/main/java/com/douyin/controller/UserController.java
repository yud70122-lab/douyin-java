package com.douyin.controller;

import com.douyin.common.result.Result;
import com.douyin.common.utils.CacheHelper;
import com.douyin.service.UserService;
import com.douyin.vo.UserSyncVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final CacheHelper cacheHelper;
    private final UserService userService;

    @GetMapping("/sync")
    public Result<UserSyncVO> syncData(
            @RequestHeader(value = "X-Version", required = false) String clientVersion,
            @RequestParam(required = false) String version,
            @RequestParam(required = false, defaultValue = "false") Boolean fullSync) {

        log.info("用户数据同步: clientVersion={}, version={}, fullSync={}", clientVersion, version, fullSync);

        UserSyncVO vo = new UserSyncVO();

        if (fullSync || version == null) {
            vo.setTags(new ArrayList<>());
            vo.setHistory(new ArrayList<>());
            vo.setCollect(new ArrayList<>());
            vo.setCart(new ArrayList<>());
            vo.setOrder(new ArrayList<>());
            vo.setHasMore(false);
        } else {
            vo.setTags(getIncrementalData("user:tags", version));
            vo.setHistory(getIncrementalData("user:history", version));
            vo.setCollect(getIncrementalData("user:collect", version));
            vo.setCart(getIncrementalData("user:cart", version));
            vo.setOrder(getIncrementalData("user:order", version));
            vo.setHasMore(false);
        }

        vo.setVersion(String.valueOf(System.currentTimeMillis()));

        return Result.success(vo);
    }

    private Object getIncrementalData(String cacheKey, String version) {
        Object cached = cacheHelper.get(cacheKey + ":" + version);
        if (cached != null) {
            return cached;
        }
        return new ArrayList<>();
    }
}
