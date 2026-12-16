package com.warehouse.module.adminops.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.Result;
import com.warehouse.module.adminops.service.RouteCatalog;
import com.warehouse.module.adminops.dto.ShippingRouteSaveRequest;
import com.warehouse.module.adminops.entity.BoxSpec;
import com.warehouse.module.adminops.entity.InsuranceConfig;
import com.warehouse.module.adminops.entity.PackServiceFee;
import com.warehouse.module.adminops.entity.RoutePriceRange;
import com.warehouse.module.adminops.entity.ShippingRoute;
import com.warehouse.module.adminops.mapper.BoxSpecMapper;
import com.warehouse.module.adminops.mapper.InsuranceConfigMapper;
import com.warehouse.module.adminops.mapper.PackServiceFeeMapper;
import com.warehouse.module.adminops.mapper.RoutePriceRangeMapper;
import com.warehouse.module.adminops.mapper.ShippingRouteMapper;
import com.warehouse.module.adminops.service.WarehouseWorkflow;
import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/ops/config")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class ConfigCenterController {
    private final RouteCatalog catalog;
    private final BoxSpecMapper boxSpecMapper;
    private final ShippingRouteMapper shippingRouteMapper;
    private final RoutePriceRangeMapper routePriceRangeMapper;
    private final PackServiceFeeMapper packServiceFeeMapper;
    private final InsuranceConfigMapper insuranceConfigMapper;
    private final PackOrderBoxMapper packOrderBoxMapper;
    private final WarehouseWorkflow warehouseWorkflow;

    public record PackageSignSetting(@NotNull Boolean enabled) {}

    @GetMapping("/package-sign")
    public Result<PackageSignSetting> packageSignSetting() {
        return Result.success(new PackageSignSetting(warehouseWorkflow.isPackageSignEnabled()));
    }

    @PutMapping("/package-sign")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PackageSignSetting> updatePackageSignSetting(@Valid @RequestBody PackageSignSetting setting) {
        warehouseWorkflow.updatePackageSign(setting.enabled());
        return Result.success(setting);
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        Map<String, Object> data = new HashMap<>();
        data.put("boxSpecs", boxSpecMapper.selectList(new LambdaQueryWrapper<BoxSpec>()
                .eq(BoxSpec::getDeleted, 0).eq(BoxSpec::getEnabled, 1).orderByDesc(BoxSpec::getId)));
        data.put("routes", shippingRouteMapper.selectList(new LambdaQueryWrapper<ShippingRoute>()
                .eq(ShippingRoute::getDeleted, 0).eq(ShippingRoute::getEnabled, 1).orderByAsc(ShippingRoute::getSortOrder).orderByDesc(ShippingRoute::getId)));
        data.put("packServiceFees", packServiceFeeMapper.selectList(new LambdaQueryWrapper<PackServiceFee>()
                .eq(PackServiceFee::getDeleted, 0).eq(PackServiceFee::getEnabled, 1).ne(PackServiceFee::getCategory, "MATERIAL").orderByDesc(PackServiceFee::getId)));
        data.put("insuranceConfigs", insuranceConfigMapper.selectList(new LambdaQueryWrapper<InsuranceConfig>()
                .eq(InsuranceConfig::getDeleted, 0).eq(InsuranceConfig::getEnabled, 1).orderByDesc(InsuranceConfig::getId)));
        return Result.success(data);
    }

    @GetMapping("/box-specs")
    public Result<List<BoxSpec>> boxSpecs(@RequestParam(required = false) String keyword) {
        return Result.success(boxSpecMapper.selectList(new LambdaQueryWrapper<BoxSpec>()
                .eq(BoxSpec::getDeleted, 0)
                .like(keyword != null && !keyword.isBlank(), BoxSpec::getBoxName, keyword)
                .orderByDesc(BoxSpec::getId)));
    }

    @PostMapping("/box-specs")
    public Result<BoxSpec> saveBoxSpec(@RequestBody BoxSpec req) {
        if (req.getBoxName()==null || req.getBoxName().isBlank() ||
                java.util.stream.Stream.of(req.getLength(),req.getWidth(),req.getHeight()).anyMatch(n->n==null || n.signum()<=0)
                || req.getPrice()==null || req.getPrice().signum()<0 || req.getCost()!=null && req.getCost().signum()<0
                || req.getTareKg()!=null && req.getTareKg().signum()<0) throw new BusinessException("请核对箱名、尺寸、自重和费用");
        if (req.getId() == null) boxSpecMapper.insert(req);
        else boxSpecMapper.updateById(req);
        return Result.success(boxSpecMapper.selectById(req.getId()));
    }

    @PostMapping("/box-specs/{id}/toggle")
    public Result<Void> toggleBox(@PathVariable Long id, @RequestParam Integer enabled) {
        BoxSpec box = boxSpecMapper.selectById(id);
        if (box == null || box.getDeleted() == 1) throw new BusinessException("箱子型号不存在");
        box.setEnabled(enabled);
        boxSpecMapper.updateById(box);
        return Result.success();
    }

    @DeleteMapping("/box-specs/{id}")
    public Result<Void> deleteBoxSpec(@PathVariable Long id) {
        long ref = packOrderBoxMapper.selectCount(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getBoxSpecId, id));
        if (ref > 0) throw new BusinessException("已被历史订单引用，不能删除，请改为禁用");
        BoxSpec box = boxSpecMapper.selectById(id);
        if (box != null) {
            box.setDeleted(1);
            boxSpecMapper.updateById(box);
        }
        return Result.success();
    }

    @GetMapping("/shipping-routes")
    public Result<List<Map<String, Object>>> routes(@RequestParam(required = false) String keyword) {
        List<ShippingRoute> routes = shippingRouteMapper.selectList(new LambdaQueryWrapper<ShippingRoute>()
                .eq(ShippingRoute::getDeleted, 0)
                .like(keyword != null && !keyword.isBlank(), ShippingRoute::getRouteName, keyword)
                .orderByAsc(ShippingRoute::getSortOrder).orderByDesc(ShippingRoute::getId));
        List<Map<String, Object>> data = routes.stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            var c = catalog.channel(r.getDefaultCostChannelId());
            if (c != null && Integer.valueOf(1).equals(c.getArchived())) return m;
            m.put("channel", catalog.display(c));
            m.put("route", r);
            m.put("priceRanges", routePriceRangeMapper.selectList(new LambdaQueryWrapper<RoutePriceRange>()
                    .eq(RoutePriceRange::getRouteId, r.getId()).eq(RoutePriceRange::getDeleted, 0).orderByAsc(RoutePriceRange::getStartWeight)));
            return m;
        }).toList();
        return Result.success(data.stream().filter(item -> !item.isEmpty()).toList());
    }

    @PostMapping("/shipping-routes")
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> saveRoute(@RequestBody ShippingRouteSaveRequest req) {
        catalog.prepare(req);
        ShippingRoute route = new ShippingRoute();
        route.setMinimumFee(defDecimal(req.getMinimumFee(), BigDecimal.ZERO));
        route.setId(req.getId());
        route.setRouteName(req.getRouteName());
        route.setRegionId(req.getRegionId());
        route.setExpressId(req.getExpressId());
        route.setDefaultCostChannelId(req.getDefaultCostChannelId());
        route.setWeightLimit(req.getWeightLimit());
        route.setIsGroupRoute(defInt(req.getIsGroupRoute(), 0));
        route.setIsRecommended(defInt(req.getIsRecommended(), 0));
        route.setSortOrder(defInt(req.getSortOrder(), 0));
        route.setEnabled(defInt(req.getEnabled(), 1));
        route.setPricingScope(defStr(req.getPricingScope(), "PACKAGE"));
        route.setFreightCalcMode(defStr(req.getFreightCalcMode(), "MODE1"));
        route.setVolumeWeightFactor(defDecimal(req.getVolumeWeightFactor(), new BigDecimal("6000")));
        route.setBillingMethod(defStr(req.getBillingMethod(), "FIRST_WEIGHT"));
        route.setRoundingUnit(defDecimal(req.getRoundingUnit(), new BigDecimal("0.1")));
        route.setFirstWeightPrice(defDecimal(req.getFirstWeightPrice(), BigDecimal.ZERO));
        route.setFirstWeightGram(defInt(req.getFirstWeightGram(), 0));
        route.setAdditionalGram(defInt(req.getAdditionalGram(), 100));
        route.setAdditionalPrice(defDecimal(req.getAdditionalPrice(), BigDecimal.ZERO));
        if (route.getId() == null) shippingRouteMapper.insert(route);
        else shippingRouteMapper.updateById(route);

        routePriceRangeMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RoutePriceRange>()
                .eq(RoutePriceRange::getRouteId, route.getId())
                .set(RoutePriceRange::getDeleted, 1));
        if (req.getPriceRanges() != null) {
            for (ShippingRouteSaveRequest.RangeItem item : req.getPriceRanges()) {
                RoutePriceRange r = new RoutePriceRange();
                r.setRouteId(route.getId());
                r.setStartWeight(defDecimal(item.getStartWeight(), BigDecimal.ZERO));
                r.setEndWeight(defDecimal(item.getEndWeight(), BigDecimal.ZERO));
                r.setType(defStr(item.getType(), "RANGE"));
                r.setPrice(defDecimal(item.getPrice(), BigDecimal.ZERO));
                r.setDeleted(0);
                routePriceRangeMapper.insert(r);
            }
        }
        return Result.success(route.getId());
    }

    @PostMapping("/shipping-routes/{id}/toggle")
    @Transactional
    public Result<Void> toggleRoute(@PathVariable Long id, @RequestParam Integer enabled) {
        ShippingRoute route = shippingRouteMapper.selectById(id);
        if (route == null || route.getDeleted() == 1) throw new BusinessException("线路不存在");
        if (enabled != 0 && enabled != 1) throw new BusinessException("无效的状态");
        if (!catalog.enable(id, enabled)) return Result.success();
        route.setEnabled(enabled);
        shippingRouteMapper.updateById(route);
        return Result.success();
    }

    @DeleteMapping("/shipping-routes/{id}")
    @Transactional
    public Result<Void> deleteRoute(@PathVariable Long id) {
        catalog.retire(id);
        long ref = packOrderBoxMapper.selectCount(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getRouteId, id));
        if (ref > 0) throw new BusinessException("已被历史订单引用，不能删除，请改为禁用");
        ShippingRoute route = shippingRouteMapper.selectById(id);
        if (route != null) {
            route.setDeleted(1);
            shippingRouteMapper.updateById(route);
        }
        return Result.success();
    }

    @GetMapping("/pack-service-fees")
    public Result<List<PackServiceFee>> packServiceFees(@RequestParam(required = false) String keyword) {
        return Result.success(packServiceFeeMapper.selectList(new LambdaQueryWrapper<PackServiceFee>()
                .eq(PackServiceFee::getDeleted, 0)
                .like(keyword != null && !keyword.isBlank(), PackServiceFee::getName, keyword)
                .orderByDesc(PackServiceFee::getId)));
    }

    @PostMapping("/pack-service-fees")
    public Result<PackServiceFee> savePackServiceFee(@RequestBody PackServiceFee req) {
        if (req.getPrice()==null || req.getPrice().signum()<0 || req.getName()==null || req.getName().isBlank()) throw new BusinessException("请核对名称及价格");
        if (req.getId() == null) packServiceFeeMapper.insert(req);
        else packServiceFeeMapper.updateById(req);
        return Result.success(packServiceFeeMapper.selectById(req.getId()));
    }

    @PostMapping("/pack-service-fees/{id}/toggle")
    public Result<Void> togglePackServiceFee(@PathVariable Long id, @RequestParam Integer enabled) {
        PackServiceFee cfg = packServiceFeeMapper.selectById(id);
        if (cfg == null || cfg.getDeleted() == 1) throw new BusinessException("打包服务费配置不存在");
        cfg.setEnabled(enabled);
        packServiceFeeMapper.updateById(cfg);
        return Result.success();
    }

    @DeleteMapping("/pack-service-fees/{id}")
    public Result<Void> deletePackServiceFee(@PathVariable Long id) {
        long ref = packOrderBoxMapper.selectCount(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getServiceFeeId, id));
        if (ref > 0) throw new BusinessException("已被历史订单引用，不能删除，请改为禁用");
        PackServiceFee cfg = packServiceFeeMapper.selectById(id);
        if (cfg != null) {
            cfg.setDeleted(1);
            packServiceFeeMapper.updateById(cfg);
        }
        return Result.success();
    }

    @GetMapping("/insurance-configs")
    public Result<List<InsuranceConfig>> insuranceConfigs(@RequestParam(required = false) String keyword) {
        return Result.success(insuranceConfigMapper.selectList(new LambdaQueryWrapper<InsuranceConfig>()
                .eq(InsuranceConfig::getDeleted, 0)
                .like(keyword != null && !keyword.isBlank(), InsuranceConfig::getName, keyword)
                .orderByDesc(InsuranceConfig::getId)));
    }

    @PostMapping("/insurance-configs")
    public Result<InsuranceConfig> saveInsuranceConfig(@RequestBody InsuranceConfig req) {
        if (req.getName()==null || req.getName().isBlank() || req.getMaxAmount()!=null && req.getMaxAmount().signum()<0
                || !("FIXED".equals(req.getInsuranceType()) && req.getFixedAmount()!=null && req.getFixedAmount().signum()>=0
                    || "PERCENT".equals(req.getInsuranceType()) && req.getPercent()!=null && req.getPercent().signum()>=0
                    && req.getPercent().compareTo(BigDecimal.ONE)<=0)) throw new BusinessException("请核对保险名称、价格和上限");
        if (req.getId() == null) insuranceConfigMapper.insert(req);
        else insuranceConfigMapper.updateById(req);
        return Result.success(insuranceConfigMapper.selectById(req.getId()));
    }

    @PostMapping("/insurance-configs/{id}/toggle")
    public Result<Void> toggleInsuranceConfig(@PathVariable Long id, @RequestParam Integer enabled) {
        InsuranceConfig cfg = insuranceConfigMapper.selectById(id);
        if (cfg == null || cfg.getDeleted() == 1) throw new BusinessException("保险配置不存在");
        cfg.setEnabled(enabled);
        insuranceConfigMapper.updateById(cfg);
        return Result.success();
    }

    @DeleteMapping("/insurance-configs/{id}")
    public Result<Void> deleteInsuranceConfig(@PathVariable Long id) {
        long ref = packOrderBoxMapper.selectCount(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getInsuranceConfigId, id));
        if (ref > 0) throw new BusinessException("已被历史订单引用，不能删除，请改为禁用");
        InsuranceConfig cfg = insuranceConfigMapper.selectById(id);
        if (cfg != null) {
            cfg.setDeleted(1);
            insuranceConfigMapper.updateById(cfg);
        }
        return Result.success();
    }

    @GetMapping("/shipping-routes/{id}/estimate")
    public Result<Map<String, Object>> estimate(@PathVariable Long id,
                                                @RequestParam(defaultValue = "0") BigDecimal actualWeight,
                                                @RequestParam(defaultValue = "0") BigDecimal lengthCm,
                                                @RequestParam(defaultValue = "0") BigDecimal widthCm,
                                                @RequestParam(defaultValue = "0") BigDecimal heightCm) {
        ShippingRoute route = shippingRouteMapper.selectById(id);
        if (route == null || route.getDeleted() == 1 || route.getEnabled() == 0) throw new BusinessException("线路不可用");
        BigDecimal volumeFactor = defDecimal(route.getVolumeWeightFactor(), new BigDecimal("6000"));
        BigDecimal volumeWeight = lengthCm.multiply(widthCm).multiply(heightCm)
                .divide(volumeFactor, 3, RoundingMode.HALF_UP);
        BigDecimal billingWeight = switch (defStr(route.getBillingMethod(), "FIRST_WEIGHT")) {
            case "VOLUME" -> volumeWeight;
            default -> actualWeight.max(volumeWeight);
        };
        BigDecimal rounded = roundUp(billingWeight, defDecimal(route.getRoundingUnit(), new BigDecimal("0.1")));

        BigDecimal fee = BigDecimal.ZERO;
        List<RoutePriceRange> ranges = routePriceRangeMapper.selectList(new LambdaQueryWrapper<RoutePriceRange>()
                .eq(RoutePriceRange::getRouteId, route.getId()).eq(RoutePriceRange::getDeleted, 0).orderByAsc(RoutePriceRange::getStartWeight));
        RoutePriceRange hit = ranges.stream().filter(r ->
                rounded.compareTo(defDecimal(r.getStartWeight(), BigDecimal.ZERO)) >= 0
                        && rounded.compareTo(defDecimal(r.getEndWeight(), new BigDecimal("999999"))) <= 0
        ).findFirst().orElse(null);
        if (hit != null) {
            fee = defDecimal(hit.getPrice(), BigDecimal.ZERO);
        } else {
            int fw = defInt(route.getFirstWeightGram(), 0);
            int ag = Math.max(defInt(route.getAdditionalGram(), 100), 1);
            BigDecimal grams = rounded.multiply(new BigDecimal("1000"));
            fee = defDecimal(route.getFirstWeightPrice(), BigDecimal.ZERO);
            if (grams.compareTo(new BigDecimal(fw)) > 0) {
                BigDecimal extraGram = grams.subtract(new BigDecimal(fw));
                BigDecimal steps = extraGram.divide(new BigDecimal(ag), 0, RoundingMode.CEILING);
                fee = fee.add(steps.multiply(defDecimal(route.getAdditionalPrice(), BigDecimal.ZERO)));
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("billingMethod", route.getBillingMethod());
        data.put("volumeWeightFactor", route.getVolumeWeightFactor());
        data.put("roundingUnit", route.getRoundingUnit());
        data.put("weightLimit", route.getWeightLimit());
        data.put("volumeWeight", volumeWeight);
        data.put("billingWeight", rounded);
        data.put("routeFee", fee.max(defDecimal(route.getMinimumFee(), BigDecimal.ZERO)));
        var channel = catalog.channel(route.getDefaultCostChannelId());
        data.put("overWeightLimit", route.getWeightLimit()!=null && route.getWeightLimit().signum()>0 && actualWeight.compareTo(route.getWeightLimit())>0
                || channel!=null && channel.getMinWeightKg()!=null && actualWeight.compareTo(channel.getMinWeightKg())<0);
        data.put("overLengthLimit", channel!=null && channel.getLongestSideCm()!=null && channel.getLongestSideCm().signum()>0
                && lengthCm.max(widthCm).max(heightCm).compareTo(channel.getLongestSideCm())>0);
        return Result.success(data);
    }

    private static BigDecimal roundUp(BigDecimal value, BigDecimal unit) {
        if (value == null || unit == null || unit.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return value.divide(unit, 0, RoundingMode.CEILING).multiply(unit);
    }
    private static Integer defInt(Integer v, int d) { return v == null ? d : v; }
    private static String defStr(String v, String d) { return (v == null || v.isBlank()) ? d : v; }
    private static BigDecimal defDecimal(BigDecimal v, BigDecimal d) { return v == null ? d : v; }
}
