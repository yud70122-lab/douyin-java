package com.douyin.common.aspect;

import cn.hutool.core.util.ArrayUtil;
import com.alibaba.fastjson2.JSON;
import com.douyin.common.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Aspect
@Component
public class LogAspect {

    @Pointcut("execution(* com.douyin.controller..*.*(..))")
    public void logPointCut() {
    }

    @Around("logPointCut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        String className = method.getDeclaringClass().getName();
        String methodName = method.getName();

        String ip = request != null ? IpUtils.getIpAddr(request) : "unknown";
        String uri = request != null ? request.getRequestURI() : "unknown";
        String httpMethod = request != null ? request.getMethod() : "unknown";

        Map<String, Object> params = getParams(point, signature);

        log.info("请求开始 => IP: {}, URI: {}, Method: {}#{}, HTTP: {}, Params: {}",
                ip, uri, className, methodName, httpMethod,
                params.isEmpty() ? "{}" : JSON.toJSONString(params));

        Object result;
        try {
            result = point.proceed();
        } catch (Throwable e) {
            long cost = System.currentTimeMillis() - startTime;
            log.error("请求异常 => IP: {}, URI: {}, Method: {}#{}, Cost: {}ms, Error: {}",
                    ip, uri, className, methodName, cost, e.getMessage(), e);
            throw e;
        }

        long cost = System.currentTimeMillis() - startTime;
        String resultStr = result != null ? JSON.toJSONString(result) : "null";
        if (resultStr.length() > 2000) {
            resultStr = resultStr.substring(0, 2000) + "...(truncated)";
        }

        log.info("请求结束 => IP: {}, URI: {}, Method: {}#{}, Cost: {}ms, Result: {}",
                ip, uri, className, methodName, cost, resultStr);

        return result;
    }

    private Map<String, Object> getParams(ProceedingJoinPoint point, MethodSignature signature) {
        Map<String, Object> params = new HashMap<>();
        String[] paramNames = signature.getParameterNames();
        Object[] paramValues = point.getArgs();

        if (ArrayUtil.isEmpty(paramNames) || ArrayUtil.isEmpty(paramValues)) {
            return params;
        }

        for (int i = 0; i < paramNames.length; i++) {
            Object value = paramValues[i];
            if (value instanceof MultipartFile file) {
                params.put(paramNames[i], "MultipartFile: " + file.getOriginalFilename());
            } else if (value instanceof MultipartFile[] files) {
                params.put(paramNames[i], "MultipartFile[]: " + files.length + " files");
            } else if (value instanceof HttpServletRequest
                    || value instanceof jakarta.servlet.http.HttpServletResponse) {
                continue;
            } else {
                params.put(paramNames[i], value);
            }
        }
        return params;
    }
}
