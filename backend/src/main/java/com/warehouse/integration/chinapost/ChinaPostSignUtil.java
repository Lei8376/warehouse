package com.warehouse.integration.chinapost;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 中国邮政接口签名工具
 * 算法：MD5(签名内容 + 密钥) → Base64 → URL编码
 * 参考文档第1.4节
 */
public class ChinaPostSignUtil {

    /**
     * 生成数字签名
     *
     * @param signContent 参与签名的字段内容（已拼接好的字符串）
     * @param secret      密钥
     * @return Base64编码后的签名字符串（未做URL编码，由调用方决定）
     */
    public static String sign(String signContent, String secret) {
        try {
            String toSign = signContent + secret;
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            byte[] md5Bytes = md5.digest(toSign.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(md5Bytes);
        } catch (Exception e) {
            throw new RuntimeException("中国邮政签名生成失败", e);
        }
    }

    /**
     * 验证签名
     */
    public static boolean verify(String signContent, String secret, String expectedSign) {
        return sign(signContent, secret).equals(expectedSign);
    }
}
