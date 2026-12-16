package com.warehouse.module.adminops.controller;

import com.warehouse.common.BusinessException;
import com.warehouse.common.Result;
import com.warehouse.integration.huomc.HuoMcApiConfig;
import com.warehouse.integration.huomc.HuoMcApiService;
import com.warehouse.module.adminops.mapper.WarehouseWorkflowMapper;
import com.warehouse.module.payment.WechatPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/admin/ops/config")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class ConnectionController {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final HuoMcApiService carrier;
    private final HuoMcApiConfig config;
    private final WechatPaymentService payments;
    private final WarehouseWorkflowMapper workflow;

    public record Photos(boolean pack) {}
    @GetMapping("/photos")
    public Result<Photos> photos() {
        return Result.success(new Photos(workflow.packPhotoRequired()));
    }

    @PutMapping("/photos")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Photos> savePhotos(@RequestBody Photos photos) {
        workflow.photos(photos.pack());
        return Result.success(photos);
    }

    public record PhotoShortcut(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(
                    regexp = "CTRL|(?:CTRL\\+)?(?:ALT\\+)?(?:SHIFT\\+)?(?:META\\+)?(?:ENTER|Space|Key[A-Z]|Digit[0-9]|Numpad[0-9]|Numpad(?:Add|Subtract|Multiply|Divide|Decimal|Equal)|F(?:[1-9]|1[0-2])|Backquote|Minus|Equal|BracketLeft|BracketRight|Backslash|Semicolon|Quote|Comma|Period|Slash)",
                    message = "请选择支持的单键或组合键作为拍照快捷键")
            String key) {}

    @GetMapping("/photo-shortcut")
    public Result<PhotoShortcut> photoShortcut() {
        return Result.success(new PhotoShortcut(workflow.photoShortcut()));
    }

    @PutMapping("/photo-shortcut")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PhotoShortcut> savePhotoShortcut(@jakarta.validation.Valid @RequestBody PhotoShortcut shortcut) {
        workflow.setPhotoShortcut(shortcut.key());
        return Result.success(shortcut);
    }

    private boolean configured() {
        return StringUtils.hasText(config.getTokenId()) && StringUtils.hasText(config.getAccessToken());
    }

    @GetMapping("/products")
    public Result<?> products() {
        return Result.success(db.queryForList("""
            SELECT p.product_code AS productCode,p.product_name AS productName,p.remark,p.available,p.synced_at AS syncedAt,
              (SELECT GROUP_CONCAT(c.name ORDER BY c.name SEPARATOR '、') FROM logistics_channel c
                WHERE c.huomc_product_code=p.product_code AND c.deleted=0 AND c.archived=0 AND c.provider_type='HUOMC') AS linked
            FROM carrier_products p ORDER BY p.available DESC,p.product_name
            """));
    }

    @GetMapping("/connections")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> status() {
        return Result.success(Map.of("configured", configured(), "endpoint", java.net.URI.create(config.getBaseUrl()).getHost(),
                "wechat",payments.isEnabled(), "logs",db.queryForList("SELECT id,action,success,summary,created_at AS createdAt FROM integration_events ORDER BY id DESC LIMIT 200")));
    }

    @PostMapping("/connections/{action}")
    @PreAuthorize("hasRole('ADMIN')")
    public synchronized Result<Integer> connect(@PathVariable String action) {
        if (!Set.of("sync","test").contains(action)) throw new BusinessException("无效操作");
        if (!configured()) throw new BusinessException("请先在服务器配置货满舱凭据");
        boolean sync = action.equals("sync");
        String label = sync ? "同步运输产品" : "测试物流连接";
        try {
            var products = carrier.queryProducts();
            if (products==null || sync && products.isEmpty()) throw new IllegalStateException();
            if (sync) tx.executeWithoutResult(status -> {
                db.update("UPDATE carrier_products SET available=0");
                Set<String> codes = new HashSet<>();
                for (var product : products) {
                    if (!StringUtils.hasText(product.getProductCode()) || !StringUtils.hasText(product.getProductName())
                            || !codes.add(product.getProductCode())) throw new IllegalStateException();
                    db.update("""
                       INSERT INTO carrier_products(product_code,product_name,remark,available,synced_at) VALUES (?,?,?,1,NOW())
                       ON DUPLICATE KEY UPDATE product_name=VALUES(product_name),remark=VALUES(remark),available=1,synced_at=NOW()
                       """,product.getProductCode(), product.getProductName(), product.getRemark());
                }
            });
            db.update("INSERT INTO integration_events(action,success,summary) VALUES (?,1,?)",label,"返回 "+products.size()+" 项产品");
            return Result.success(products.size());
        } catch (RuntimeException e) {
            db.update("INSERT INTO integration_events(action,success,summary) VALUES (?,0,?)",label,"请求失败或产品数据无效");
            throw new BusinessException("无法获取有效产品列表，已保留原数据，请检查接口和凭据");
        }
    }
}
