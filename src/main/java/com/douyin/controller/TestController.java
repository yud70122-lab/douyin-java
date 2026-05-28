package com.douyin.controller;

import com.douyin.common.annotation.RateLimiter;
import com.douyin.common.result.Result;
import com.douyin.dto.TestDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/test")
public class TestController {

    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("Hello, Douyin!");
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("name", "test");
        return Result.success(data);
    }

    @PostMapping
    @RateLimiter(limit = 10, timeWindow = 60000)
    public Result<TestDTO> create(@Valid @RequestBody TestDTO dto) {
        return Result.success(dto);
    }
}
