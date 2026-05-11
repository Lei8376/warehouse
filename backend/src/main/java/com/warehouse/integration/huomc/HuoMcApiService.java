package com.warehouse.integration.huomc;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 货满舱（维斯特诺）OMS API 服务
 *
 * 认证流程（官方文档）：
 *   每次请求 Header 中需携带：
 *     TokenID:   货满舱分配的 Token ID
 *     Timestamp: 当前秒级时间戳
 *     Sign:      MD5(MD5(AccessToken) + Timestamp) 大写
 *
 * 可插拔说明：
 *   当前实现调用货满舱平台 API。
 *   未来自研物流对接时，只需修改此类的实现，上层 WmsServiceImpl 无需变动。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HuoMcApiService {

    private final HuoMcApiConfig config;
    private final ObjectMapper objectMapper;

    private static final String CREATE_ORDER = "/api/Service/CreateOrder";
    private static final String PRINT_LABEL  = "/api/Service/PrintLable";
    private static final String REMOVE_ORDER = "/api/Service/RemoveOrder";
    private static final String QUERY_TRACK  = "/api/Service/QueryOrderTracking";
    private static final String QUERY_PRODUCT= "/api/Service/QueryProduct";
    private static final String TRIAL_FEE    = "/api/Service/TrialChargeWeight";

    // ======================== 核心业务方法 ========================

    /**
     * 创建运单（下单）
     * 接口：POST /api/Service/CreateOrder
     *
     * @return 创建结果，包含 serverHawbCode（货满舱运单号）和 channelHawbCode（末端渠道运单号）
     */
    public HuoMcOrderResponse.CreateOrderData createOrder(HuoMcOrderRequest request) {
        String url = config.getBaseUrl() + CREATE_ORDER;
        String responseBody = doPost(url, request);

        try {
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});

            if (!Boolean.TRUE.equals(resp.get("success"))) {
                String msg = String.valueOf(resp.getOrDefault("msg", "未知错误"));
                log.error("货满舱创建运单失败: {}", msg);
                throw new RuntimeException("货满舱创建运单失败: " + msg);
            }

            Object data = resp.get("data");
            HuoMcOrderResponse.CreateOrderData result =
                    objectMapper.convertValue(data, HuoMcOrderResponse.CreateOrderData.class);
            log.info("货满舱创建运单成功，客户单号：{}，系统单号：{}，渠道单号：{}",
                    result.getShipperHawbCode(), result.getServerHawbCode(), result.getChannelHawbCode());
            return result;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析货满舱创建运单响应失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取运单面单标签（PDF URL）
     * 接口：POST /api/Service/PrintLable（官方拼写如此）
     *
     * @param shipperHawbCode 客户参考号
     * @return 面单 PDF 的 URL 地址
     */
    public String getLabelUrl(String shipperHawbCode) {
        String url = config.getBaseUrl() + PRINT_LABEL;

        Map<String, Object> body = new HashMap<>();
        body.put("shipperHawbCode", shipperHawbCode);

        String responseBody = doPost(url, body);
        try {
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});

            if (!Boolean.TRUE.equals(resp.get("success"))) {
                throw new RuntimeException("货满舱获取面单失败: " + resp.get("msg"));
            }

            String labelUrl = String.valueOf(resp.get("data"));
            log.info("货满舱面单获取成功，单号：{}，URL：{}", shipperHawbCode, labelUrl);
            return labelUrl;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析货满舱面单响应失败: " + e.getMessage(), e);
        }
    }

    /**
     * 删除运单（撤单）
     * 接口：GET /api/Service/RemoveOrder?shipperHawbCode=xxx
     *
     * @param shipperHawbCode 客户参考号
     * @return true=删除成功
     */
    public boolean removeOrder(String shipperHawbCode) {
        String url = config.getBaseUrl() + REMOVE_ORDER + "?shipperHawbCode=" + shipperHawbCode;
        try {
            String responseBody = doGet(url);
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});
            boolean success = Boolean.TRUE.equals(resp.get("success"));
            if (!success) {
                log.warn("货满舱删除运单失败，单号：{}，原因：{}", shipperHawbCode, resp.get("msg"));
            }
            return success;
        } catch (Exception e) {
            log.error("调用货满舱删除运单接口异常: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 查询运单轨迹
     * 接口：POST /api/Service/QueryOrderTracking
     *
     * @param shipperHawbCodes 客户参考号列表（可批量）
     */
    public List<HuoMcOrderResponse.TrackingData> queryTracking(List<String> shipperHawbCodes) {
        String url = config.getBaseUrl() + QUERY_TRACK;

        Map<String, Object> body = new HashMap<>();
        body.put("shipperHawbCode", shipperHawbCodes);

        String responseBody = doPost(url, body);
        try {
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});

            if (!Boolean.TRUE.equals(resp.get("success"))) {
                throw new RuntimeException("货满舱查询轨迹失败: " + resp.get("msg"));
            }

            Object data = resp.get("data");
            return objectMapper.convertValue(data,
                    new TypeReference<List<HuoMcOrderResponse.TrackingData>>() {});

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析货满舱轨迹响应失败: " + e.getMessage(), e);
        }
    }

    /**
     * 费用试算（运费询价）
     * 接口：POST /api/Service/TrialChargeWeight
     *
     * @param request 与创建运单格式一致（去掉部分非必填字段）
     * @return 试算结果列表，包含多个可用产品的报价
     */
    public List<HuoMcOrderResponse.TrialFeeData> trialFee(HuoMcOrderRequest request) {
        String url = config.getBaseUrl() + TRIAL_FEE;
        String responseBody = doPost(url, request);
        try {
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});

            if (!Boolean.TRUE.equals(resp.get("success"))) {
                throw new RuntimeException("货满舱费用试算失败: " + resp.get("msg"));
            }

            Object data = resp.get("data");
            return objectMapper.convertValue(data,
                    new TypeReference<List<HuoMcOrderResponse.TrialFeeData>>() {});

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析货满舱费用试算响应失败: " + e.getMessage(), e);
        }
    }

    /**
     * 查询可用运输方式列表
     * 接口：GET /api/Service/QueryProduct
     */
    public List<HuoMcOrderResponse.ProductData> queryProducts() {
        String url = config.getBaseUrl() + QUERY_PRODUCT;
        try {
            String responseBody = doGet(url);
            Map<String, Object> resp = objectMapper.readValue(responseBody,
                    new TypeReference<Map<String, Object>>() {});

            if (!Boolean.TRUE.equals(resp.get("success"))) {
                throw new RuntimeException("货满舱查询运输方式失败: " + resp.get("msg"));
            }

            Object data = resp.get("data");
            return objectMapper.convertValue(data,
                    new TypeReference<List<HuoMcOrderResponse.ProductData>>() {});

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("查询货满舱运输方式失败: " + e.getMessage(), e);
        }
    }

    // ======================== HTTP 工具方法 ========================

    private String doPost(String url, Object body) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = buildHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String jsonBody = objectMapper.writeValueAsString(body);
            HttpEntity<String> entity = new HttpEntity<>(jsonBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("货满舱 HTTP 错误: " + response.getStatusCode());
            }
            return response.getBody();

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用货满舱接口异常 [POST " + url + "]: " + e.getMessage(), e);
        }
    }

    private String doGet(String url) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = buildHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("货满舱 HTTP 错误: " + response.getStatusCode());
            }
            return response.getBody();

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用货满舱接口异常 [GET " + url + "]: " + e.getMessage(), e);
        }
    }

    /**
     * 构建请求头
     * 官方文档规定每次请求须携带：
     *   TokenID:   货满舱平台分配的 Token ID
     *   Timestamp: 当前秒级时间戳
     *   Sign:      MD5(MD5(AccessToken)+Timestamp) 大写
     */
    private HttpHeaders buildHeaders() {
        long timestamp = HuoMcSignUtil.currentTimestamp();
        String sign = HuoMcSignUtil.sign(config.getAccessToken(), timestamp);

        HttpHeaders headers = new HttpHeaders();
        headers.set("TokenID", config.getTokenId());
        headers.set("Timestamp", String.valueOf(timestamp));
        headers.set("Sign", sign);
        return headers;
    }
}
