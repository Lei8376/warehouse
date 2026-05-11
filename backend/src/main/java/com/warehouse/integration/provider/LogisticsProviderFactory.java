package com.warehouse.integration.provider;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 物流供应商工厂（策略模式）
 *
 * Spring 启动时自动注入所有 LogisticsProvider 实现类列表，
 * 通过 providerType 字符串动态选择对应供应商，实现零侵入扩展。
 *
 * 扩展方式：新增供应商时只需：
 *   1. 实现 LogisticsProvider 接口
 *   2. 标注 @Component
 *   无需修改此类或 WmsServiceImpl
 */
@Component
public class LogisticsProviderFactory {

    private final Map<String, LogisticsProvider> providers;

    public LogisticsProviderFactory(List<LogisticsProvider> providerList) {
        this.providers = providerList.stream()
                .collect(Collectors.toMap(LogisticsProvider::getProviderType, Function.identity()));
    }

    /**
     * 根据 providerType 获取对应的物流供应商实现
     *
     * @param providerType 供应商类型（如 HUOMC / CHINA_POST / MANUAL）
     * @return 对应供应商实现，若不存在则返回 null
     */
    public LogisticsProvider getProvider(String providerType) {
        return providers.get(providerType);
    }

    public boolean hasAutoProvider(String providerType) {
        return providerType != null && providers.containsKey(providerType);
    }
}
