package com.warehouse.module.adminops.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.module.adminops.dto.ShippingRouteSaveRequest;
import com.warehouse.module.adminops.entity.ShippingRoute;
import com.warehouse.module.adminops.mapper.ShippingRouteMapper;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.adminops.entity.RoutePriceRange;
import com.warehouse.module.adminops.mapper.RoutePriceRangeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RouteCatalog {
    private final LogisticsChannelMapper channels;
    private final ShippingRouteMapper routes;
    private final PackOrderMapper orders;
    private final RoutePriceRangeMapper ranges;

    public ShippingRoute route(Long channelId) {
        if (channelId == null) return null;
        return routes.selectOne(new LambdaQueryWrapper<ShippingRoute>()
                .eq(ShippingRoute::getDefaultCostChannelId, channelId).eq(ShippingRoute::getDeleted, 0)
                .orderByAsc(ShippingRoute::getId).last("LIMIT 1"));
    }

    public LogisticsChannel channel(Long id) {
        return id == null ? null : channels.selectById(id);
    }

    public Map<String,Object> display(LogisticsChannel c) {
        Map<String,Object> data = new HashMap<>();
        if (c == null) return data;
        data.put("code", c.getCode());
        data.put("providerType", c.getProviderType());
        data.put("huomcProductCode", c.getHuomcProductCode());
        data.put("supportedNations", c.getSupportedNations());
        data.put("warehouseCodes", c.getWarehouseCodes());
        data.put("restrictedFlags", c.getRestrictedFlags());
        data.put("requiredFields", c.getRequiredFields());
        data.put("customerVisible", c.getCustomerVisible());
        data.put("transitDays", c.getTransitDays());
        data.put("transferType", c.getTransferType());
        data.put("minWeightKg", c.getMinWeightKg());
        data.put("longestSideCm", c.getLongestSideCm());
        data.put("description", c.getDescription());
        return data;
    }

    private boolean used(Long channelId) {
        return orders.selectCount(new LambdaQueryWrapper<PackOrder>().eq(PackOrder::getChannelId,channelId)) > 0;
    }

    private LogisticsChannel locked(Long routeId) {
        ShippingRoute route = routes.selectOne(new LambdaQueryWrapper<ShippingRoute>()
                .eq(ShippingRoute::getId,routeId).eq(ShippingRoute::getDeleted,0).last("FOR UPDATE"));
        if (route == null) throw new BusinessException("线路不存在");
        if (route.getDefaultCostChannelId() == null) return null;
        var c = channels.selectOne(new LambdaQueryWrapper<LogisticsChannel>()
                .eq(LogisticsChannel::getId, route.getDefaultCostChannelId()).last("FOR UPDATE"));
        if (c == null || Integer.valueOf(1).equals(c.getArchived())) throw new BusinessException("线路已变更，请刷新");
        return c;
    }

    public void retire(Long routeId) {
        var c = locked(routeId);
        if (c == null) return;
        if (used(c.getId())) throw new BusinessException("已有订单使用该线路，请改为停用");
        c.setStatus(0);
        c.setArchived(1);
        channels.updateById(c);
    }

    public boolean enable(Long routeId, int enabled) {
        var c = locked(routeId);
        if (c == null || (enabled == 1 && "HUOMC".equals(c.getProviderType()) && !StringUtils.hasText(c.getHuomcProductCode())))
            throw new BusinessException("请先编辑线路，完成接口关联");
        if (Objects.equals(c.getStatus(), enabled)) return true;
        if (used(c.getId())) {
            var route = routes.selectById(routeId);
            c.setArchived(1);
            channels.updateById(c);
            c.setId(null);
            c.setArchived(0);
            c.setStatus(enabled);
            c.setCreatedAt(null);
            c.setUpdatedAt(null);
            c.setCode("RT-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT));
            channels.insert(c);
            route.setId(null);
            route.setCreatedAt(null);
            route.setUpdatedAt(null);
            route.setDefaultCostChannelId(c.getId());
            route.setEnabled(enabled);
            routes.insert(route);
            for (var range : ranges.selectList(new LambdaQueryWrapper<RoutePriceRange>()
                    .eq(RoutePriceRange::getRouteId,routeId).eq(RoutePriceRange::getDeleted,0))) {
                range.setId(null);
                range.setRouteId(route.getId());
                ranges.insert(range);
            }
            return false;
        }
        c.setStatus(enabled);
        channels.updateById(c);
        return true;
    }

    public void prepare(ShippingRouteSaveRequest r) {
        if (!StringUtils.hasText(r.getRouteName()) || r.getRouteName().length()>100
                || !Set.of("HUOMC","MANUAL").contains(Objects.toString(r.getProviderType(),"")))
            throw new BusinessException("请填写线路名称并选择发货方式");
        if (Objects.toString(r.getTransferType(),"").length()>10) throw new BusinessException("运输类型最多 10 个字符");
        if (r.getVolumeWeightFactor()!=null && (r.getVolumeWeightFactor().stripTrailingZeros().scale()>0 || r.getVolumeWeightFactor().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE))>0))
            throw new BusinessException("材积除数须为有效整数");
        boolean api = "HUOMC".equals(r.getProviderType());
        String product = Objects.toString(r.getHuomcProductCode(),"").strip();
        if (api && (product.length()>30 || product.isBlank())) throw new BusinessException("请选择货满舱运输产品");
        if (!Objects.toString(r.getSupportedNations(),"").matches("([A-Z]{2}(,[A-Z]{2})*)?"))
            throw new BusinessException("目的地须使用国家二字码");
        if (r.getVolumeWeightFactor()==null || r.getVolumeWeightFactor().signum()<=0 ||
                r.getRoundingUnit()==null || r.getRoundingUnit().compareTo(new BigDecimal("0.01"))<0 ||
                r.getAdditionalGram()==null || r.getAdditionalGram()<1 || r.getFirstWeightGram()==null || r.getFirstWeightGram()<0 ||
                negative(r.getAdditionalPrice(),r.getFirstWeightPrice(),r.getMinimumFee(),r.getMinWeightKg(),r.getWeightLimit(),r.getLongestSideCm()))
            throw new BusinessException("请核对计费参数，价格不能为负数，材积除数、取整单位和续重必须大于零");
        if (r.getMinWeightKg()!=null && r.getWeightLimit()!=null && r.getMinWeightKg().compareTo(r.getWeightLimit())>0)
            throw new BusinessException("最低重量不能大于最高重量");
        BigDecimal end = null;
        if (r.getPriceRanges()!=null) for (var range : r.getPriceRanges()) {
            if (range.getStartWeight()==null || range.getEndWeight()==null || range.getPrice()==null ||
                    negative(range.getStartWeight(),range.getPrice()) || range.getEndWeight().compareTo(range.getStartWeight())<=0 ||
                    end!=null && range.getStartWeight().compareTo(end)<=0)
                throw new BusinessException("请按重量递增填写区间，含两端且不能重叠");
            end = range.getEndWeight();
        }
        var c = r.getId()==null ? null : locked(r.getId());
        // Keep the old product and tariff available to orders already submitted.
        if (c!=null && used(c.getId())) {
            c.setArchived(1);
            channels.updateById(c);
            r.setId(null);
            c.setId(null);
            c.setCreatedAt(null);
            c.setUpdatedAt(null);
        }
        if (c==null) c=new LogisticsChannel();
        if (c.getId()==null) c.setCode("RT-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT));
        c.setArchived(0);
        c.setName(r.getRouteName().strip());
        c.setStatus(Objects.requireNonNullElse(r.getEnabled(),1));
        c.setSortOrder(Objects.requireNonNullElse(r.getSortOrder(),0));
        c.setDescription(Objects.toString(r.getDescription(),""));
        c.setTransferType(Objects.toString(r.getTransferType(),""));
        c.setVolumeDivisor(r.getVolumeWeightFactor().intValueExact());
        c.setProviderType(r.getProviderType());
        c.setHuomcProductCode(api ? product : "");
        c.setSupportedNations(Objects.toString(r.getSupportedNations(),""));
        c.setWarehouseCodes(Objects.toString(r.getWarehouseCodes(),""));
        c.setRestrictedFlags(Objects.toString(r.getRestrictedFlags(),""));
        c.setRequiredFields(Objects.toString(r.getRequiredFields(),""));
        c.setCustomerVisible(api && Integer.valueOf(1).equals(r.getCustomerVisible()) ? 1 : 0);
        c.setTransitDays(Objects.toString(r.getTransitDays(),""));
        c.setMinWeightKg(r.getMinWeightKg());
        c.setLongestSideCm(r.getLongestSideCm());
        if (c.getId()==null) channels.insert(c);
        else channels.updateById(c);
        r.setDefaultCostChannelId(c.getId());
    }

    private boolean negative(BigDecimal... values) {
        return Arrays.stream(values).anyMatch(n->n!=null && n.signum()<0);
    }
}
