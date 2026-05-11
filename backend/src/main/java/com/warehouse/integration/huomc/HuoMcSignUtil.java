package com.warehouse.integration.huomc;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 货满舱 API 签名工具类
 *
 * 官方文档签名规则：
 *   1. 计算 MD5(AccessToken)，结果为32位小写字符串
 *   2. 将上一步结果与 Timestamp（秒级时间戳）拼接
 *   3. 再次计算 MD5，结果转为32位大写字符串，即最终 Sign
 *
 * 示例（来自官方文档）：
 *   TokenID = 1
 *   AccessToken = AAbbcc123456
 *   Timestamp = 1577808000
 *   A. MD5("AAbbcc123456") = 45DF7618F92A4A77858D1858BB96629A（小写）
 *   B. MD5("45df7618f92a4a77858d1858bb96629a" + "1577808000") = 最终 Sign（大写）
 */
public class HuoMcSignUtil {

    private HuoMcSignUtil() {}

    /**
     * 生成货满舱请求签名
     *
     * @param accessToken 货满舱 AccessToken
     * @param timestamp   当前秒级时间戳
     * @return 32位大写 MD5 签名
     */
    public static String sign(String accessToken, long timestamp) {
        String md5Token = md5Lower(accessToken);
        return md5Upper(md5Token + timestamp);
    }

    /**
     * 获取当前秒级时间戳（Unix Epoch）
     */
    public static long currentTimestamp() {
        return System.currentTimeMillis() / 1000;
    }

    private static String md5Lower(String input) {
        return md5(input).toLowerCase();
    }

    private static String md5Upper(String input) {
        return md5(input).toUpperCase();
    }

    private static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("MD5 签名计算失败: " + e.getMessage(), e);
        }
    }
}
