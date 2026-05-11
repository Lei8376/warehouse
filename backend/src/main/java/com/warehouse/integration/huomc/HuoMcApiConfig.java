package com.warehouse.integration.huomc;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 货满舱（维斯特诺）OMS API 全局配置
 *
 * 认证说明（来自官方文档）：
 *   - 在货满舱个人中心 → API管理 中生成 TokenID 和 AccessToken
 *   - 签名算法：MD5(MD5(AccessToken) + Timestamp)，结果转大写
 *   - 每个 HTTP 请求 Header 中携带：TokenID、Timestamp、Sign
 *
 * 架构说明：
 *   此类为当前阶段使用货满舱平台的全局默认配置。
 *   未来切换为自研物流对接时，只需新增对应的 ApiService 实现，更换 application.yml 中的 providerType 即可。
 */
@Data
@Component
@ConfigurationProperties(prefix = "huomc")
public class HuoMcApiConfig {

    /** 货满舱 API 基础地址 */
    private String baseUrl = "https://vstn.huomc.com";

    /**
     * TokenID（在货满舱个人中心 → API管理 中获取）
     * 示例：745（即您提供的密钥 ID 部分）
     * 请在 application.yml 中配置，切勿硬编码
     */
    private String tokenId;

    /**
     * AccessToken（货满舱平台分配的访问令牌，用于签名生成）
     * 示例：65R6dggTkMBHYoFmssIyICvuG9Qy9PYB
     * 请在 application.yml 中配置，切勿硬编码
     */
    private String accessToken;

    /** HTTP 连接超时（毫秒） */
    private int connectTimeout = 10000;

    /** HTTP 读取超时（毫秒） */
    private int readTimeout = 30000;
}
