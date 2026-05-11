package com.warehouse.integration.chinapost;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 中国邮政新一代寄递平台 API 服务
 * 封装接口文档第2章所有核心接口的调用逻辑
 *
 * 接入流程（第二种模式，推荐）：
 *   1. 调用 submitOrderAndGetWaybill() → 获取运单号（自动完成下单）
 *   2. 调用 getLabelPdf()              → 获取面单PDF(Base64)
 *   3. （可选）调用 cancelOrder()       → 撤单
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChinaPostApiService {

    private final ChinaPostApiConfig config;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 第二种模式：订单交运 + 获取运单号（接口2.3）
     * 适用于：E邮宝、中速快件、E速宝、跨境9610、挂号小包
     *
     * @param request   已组装好的订单信息
     * @param ecCompanyId 协议客户号
     * @param secret    API密钥
     * @return 成功时返回邮政运单号（如 RV100000286CN）
     */
    public String submitOrderAndGetWaybill(ChinaPostOrderRequest request,
                                            String ecCompanyId,
                                            String secret) {
        try {
            // 序列化 logistics_interface 报文体
            String logisticsInterface = buildLogisticsInterface(request);

            // 生成签名：签名字段为 logistics_interface 内容
            String sign = ChinaPostSignUtil.sign(logisticsInterface, secret);
            String encodedSign = URLEncoder.encode(sign, StandardCharsets.UTF_8);

            // 组装 POST 表单
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("logistics_interface", logisticsInterface);
            params.add("data_digest", encodedSign);
            params.add("msg_type", "B2C_TRADE");
            params.add("ecCompanyId", ecCompanyId);
            params.add("data_type", "json");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

            RestTemplate restTemplate = buildRestTemplate();
            ResponseEntity<String> response = restTemplate.postForEntity(config.getOrderUrl(), entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("邮政接口HTTP错误: " + response.getStatusCode());
            }

            ChinaPostOrderResponse resp = objectMapper.readValue(response.getBody(), ChinaPostOrderResponse.class);
            if (!"true".equalsIgnoreCase(resp.getReturnSuccess())) {
                log.error("邮政下单失败 [{}]: {}", resp.getReturnMsg(), resp.getReturnReason());
                throw new RuntimeException("邮政下单失败: " + resp.getReturnReason()
                        + " (错误码: " + resp.getReturnMsg() + ")");
            }

            log.info("邮政下单成功，运单号: {}", resp.getMailNo());
            return resp.getMailNo();

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用中国邮政下单接口异常: " + e.getMessage(), e);
        }
    }

    /**
     * 获取面单（接口2.4）
     * 返回面单的Base64编码字符串（PDF格式），前端可直接解码显示或触发打印
     *
     * @param waybillNo   运单号（多个用英文逗号分隔，最多50个）
     * @param ecCompanyId 协议客户号
     * @param secret      API密钥
     * @return Base64编码的面单PDF内容
     */
    public String getLabelPdf(String waybillNo, String ecCompanyId, String secret) {
        try {
            // 签名字段：运单号
            String sign = ChinaPostSignUtil.sign(waybillNo, secret);
            String encodedSign = URLEncoder.encode(sign, StandardCharsets.UTF_8);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("waybillNo", waybillNo);
            params.add("data_digest", encodedSign);
            params.add("ecCompanyId", ecCompanyId);
            params.add("printType", "PDF");        // 面单格式：PDF / 100x150 / A4
            params.add("labelType", "0");           // 0=带回执，1=不带回执

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            RestTemplate restTemplate = buildRestTemplate();
            ResponseEntity<String> response = restTemplate.postForEntity(
                    config.getLabelUrl(),
                    new HttpEntity<>(params, headers),
                    String.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("邮政面单接口HTTP错误: " + response.getStatusCode());
            }

            // 响应体直接是 Base64 编码的 PDF 文件内容
            String body = response.getBody().trim();
            if (body.startsWith("{")) {
                // 出错时返回 JSON 格式错误信息
                ChinaPostOrderResponse errResp = objectMapper.readValue(body, ChinaPostOrderResponse.class);
                throw new RuntimeException("获取面单失败: " + errResp.getReturnReason()
                        + " (错误码: " + errResp.getReturnMsg() + ")");
            }

            log.info("成功获取运单号 {} 的面单PDF", waybillNo);
            return body;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("调用中国邮政面单接口异常: " + e.getMessage(), e);
        }
    }

    /**
     * 撤单（接口2.7）
     *
     * @param waybillNo   运单号
     * @param ecCompanyId 协议客户号
     * @param secret      API密钥
     * @return true=撤单成功
     */
    public boolean cancelOrder(String waybillNo, String ecCompanyId, String secret) {
        try {
            String sign = ChinaPostSignUtil.sign(waybillNo, secret);
            String encodedSign = URLEncoder.encode(sign, StandardCharsets.UTF_8);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("waybillNo", waybillNo);
            params.add("data_digest", encodedSign);
            params.add("ecCompanyId", ecCompanyId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            RestTemplate restTemplate = buildRestTemplate();
            ResponseEntity<String> response = restTemplate.postForEntity(
                    config.getCancelUrl(),
                    new HttpEntity<>(params, headers),
                    String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                return false;
            }

            ChinaPostOrderResponse resp = objectMapper.readValue(response.getBody(), ChinaPostOrderResponse.class);
            boolean success = "true".equalsIgnoreCase(resp.getReturnSuccess());
            if (!success) {
                log.warn("邮政撤单失败 [{}]: {}", resp.getReturnMsg(), resp.getReturnReason());
            }
            return success;

        } catch (Exception e) {
            log.error("调用邮政撤单接口异常: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 将订单请求对象序列化为 logistics_interface JSON 报文
     */
    private String buildLogisticsInterface(ChinaPostOrderRequest req) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("created_time", req.getCreatedTime() != null
                ? req.getCreatedTime()
                : LocalDateTime.now().format(FMT));
        body.put("sender_no", req.getSenderNo());
        body.put("mailType", req.getMailType() != null ? req.getMailType() : "");
        body.put("wh_code", req.getWhCode());
        body.put("logistics_order_no", req.getLogisticsOrderNo());
        body.put("biz_product_no", req.getBizProductNo());
        body.put("weight", req.getWeight());
        body.put("contents_total_weight", req.getContentsTotalWeight());
        body.put("contents_total_value", req.getContentsTotalValue());
        body.put("declare_curr_code", req.getDeclareCurrCode() != null ? req.getDeclareCurrCode() : "USD");
        body.put("forecastshut", req.getForecastshut() != null ? req.getForecastshut() : "0");
        body.put("mail_sign", req.getMailSign() != null ? req.getMailSign() : "2");
        body.put("declare_source", req.getDeclareSource() != null ? req.getDeclareSource() : "2");
        body.put("declare_type", req.getDeclareType() != null ? req.getDeclareType() : "1");

        if (req.getVolume() != null) body.put("volume", req.getVolume());
        if (req.getLength() != null) body.put("length", req.getLength());
        if (req.getWidth() != null) body.put("width", req.getWidth());
        if (req.getHeight() != null) body.put("height", req.getHeight());
        if (req.getTransferType() != null) body.put("transfer_type", req.getTransferType());
        if (req.getBatteryFlag() != null) body.put("battery_flag", req.getBatteryFlag());
        if (req.getMailFlag() != null) body.put("mail_flag", req.getMailFlag());
        if (req.getTaxId() != null) body.put("tax_id", req.getTaxId());
        if (req.getSTaxId() != null) body.put("s_tax_id", req.getSTaxId());
        if (req.getPrepaymentOfVat() != null) body.put("prepayment_of_vat", req.getPrepaymentOfVat());
        if (req.getValuableFlag() != null) body.put("valuable_flag", req.getValuableFlag());
        if (req.getUndeliveryOption() != null) body.put("undelivery_option", req.getUndeliveryOption());
        if (req.getBarcode() != null) body.put("barcode", req.getBarcode());
        if (req.getBatchNo() != null) body.put("batch_no", req.getBatchNo());

        if (req.getSender() != null) body.put("sender", req.getSender());
        if (req.getReceiver() != null) body.put("receiver", req.getReceiver());
        if (req.getItems() != null && !req.getItems().isEmpty()) {
            body.put("items", req.getItems());
        }

        return objectMapper.writeValueAsString(body);
    }

    private RestTemplate buildRestTemplate() {
        return new RestTemplate();
    }
}
