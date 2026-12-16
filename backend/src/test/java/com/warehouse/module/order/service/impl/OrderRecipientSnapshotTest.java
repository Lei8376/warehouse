package com.warehouse.module.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.BusinessException;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.dto.CustomerShippingDeclaration;
import jakarta.validation.Validator;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderItem;
import com.warehouse.module.order.mapper.PackOrderItemMapper;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRecipientSnapshotTest {

    @Mock private ReceiverAddressMapper addressMapper;
    @Mock private PackOrderMapper orderMapper;
    @Mock private PackOrderItemMapper orderItemMapper;
    @Mock private ParcelMapper parcelMapper;
    @Mock private UserAgentBindMapper userAgentBindMapper;
    @Mock private LogisticsChannelMapper channelMapper;
    @Mock private Validator validator;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();
    @InjectMocks private OrderServiceImpl service;

    @BeforeAll
    static void initializeParcelMapping() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test");
        assistant.setCurrentNamespace(ParcelMapper.class.getName());
        TableInfoHelper.initTableInfo(assistant, Parcel.class);
    }

    @Test
    void rejectsAnAddressOwnedByAnotherCustomerBeforeCreatingAnOrder() {
        when(addressMapper.selectById(23L)).thenReturn(address(6L));
        assertThrows(BusinessException.class, () -> service.createOrder(5L, request()));
        verifyNoInteractions(orderMapper, orderItemMapper, parcelMapper);
    }

    @Test
    void savesConfirmedAddressAsSeparateFieldsForTheLabel() {
        ReceiverAddress selectedAddress = address(5L);
        when(addressMapper.selectById(23L)).thenReturn(selectedAddress);
        LogisticsChannel channel = new LogisticsChannel();
        channel.setId(14L);
        channel.setStatus(1);
        channel.setProviderType(LogisticsChannel.ProviderType.HUOMC);
        channel.setHuomcProductCode("AUDIT");
        when(channelMapper.selectById(14L)).thenReturn(channel);
        when(validator.validate(any(CustomerShippingDeclaration.class))).thenReturn(Set.of());
        Parcel parcel = new Parcel();
        parcel.setId(41L);
        when(parcelMapper.selectList(any())).thenReturn(List.of(parcel));
        when(parcelMapper.update(isNull(), any())).thenReturn(1);
        when(orderMapper.insert(any(PackOrder.class))).thenAnswer(call -> {
            call.<PackOrder>getArgument(0).setId(101L);
            return 1;
        });

        service.createOrder(5L, request());
        selectedAddress.setAddress("Changed address book entry");

        var saved = ArgumentCaptor.forClass(PackOrder.class);
        verify(orderMapper).insert(saved.capture());
        assertEquals(23L, saved.getValue().getReceiverAddressId());
        assertEquals("Recipient", saved.getValue().getReceiverName());
        assertEquals("+15550100", saved.getValue().getReceiverPhone());
        assertEquals("US", saved.getValue().getReceiverCountry());
        assertEquals("CA", saved.getValue().getReceiverProvince());
        assertEquals("Los Angeles", saved.getValue().getReceiverCity());
        assertEquals("Central", saved.getValue().getReceiverDistrict());
        assertEquals("10 Example Street", saved.getValue().getReceiverAddress());
        var declaration = CustomerShippingDeclaration.read(objectMapper, saved.getValue().getCustomerShippingDeclaration());
        assertEquals(41L, declaration.parcels().getFirst().parcelId());
        assertEquals("Notebook", declaration.parcels().getFirst().items().getFirst().enName());
        verify(orderItemMapper).insert(any(PackOrderItem.class));
    }

    @Test
    void adminMustChooseRouteAndDeclareEveryParcel() {
        when(addressMapper.selectById(23L)).thenReturn(address(5L));
        var dto = request();
        dto.setChannelId(null);
        assertThrows(BusinessException.class, () -> service.createAdminOrder(5L, "WH", dto));
        LogisticsChannel channel = new LogisticsChannel();
        channel.setStatus(1);
        channel.setProviderType(LogisticsChannel.ProviderType.HUOMC);
        channel.setHuomcProductCode("TEST");
        when(channelMapper.selectById(14L)).thenReturn(channel);
        dto.setChannelId(14L);
        dto.setParcelIds(List.of(41L, 42L));
        assertThrows(BusinessException.class, () -> service.createAdminOrder(5L, "WH", dto));
        dto.setDeclaration(null);
        assertThrows(BusinessException.class, () -> service.createAdminOrder(5L, "WH", dto));
        verifyNoInteractions(orderMapper, orderItemMapper, parcelMapper);
    }

    @Test
    void batchDeclarationKeepsEveryProductInTheSameBox() {
        var first = request().getDeclaration().parcels().getFirst().items().getFirst();
        var second = new HuoMcShipmentDetails.DeclarationItem("笔", "Pen", BigDecimal.TEN,
                BigDecimal.ONE, BigDecimal.ONE, null, null, "plastic", false, false, false, false,
                "writing", "demo", null, null);
        var declaration = new CustomerShippingDeclaration("USD", "USD", List.of(
                new CustomerShippingDeclaration.ParcelDeclaration(41L, List.of(first, second)),
                new CustomerShippingDeclaration.ParcelDeclaration(42L, List.of(first))));
        var saved = CustomerShippingDeclaration.read(objectMapper, declaration.write(objectMapper));
        var packed = saved.forPackedOrder(new PackOrder(), java.util.Map.of(41L, "BOX1", 42L, "BOX1"));
        assertEquals(3, packed.items().size());
        assertEquals("writing", packed.items().get(1).usage());
        assertEquals("10.000", packed.items().get(1).totalPrice().toPlainString());
        assertEquals(List.of("BOX1", "BOX1", "BOX1"), packed.items().stream().map(i -> i.boxNo()).toList());
        assertThrows(BusinessException.class, () -> saved.forPackedOrder(new PackOrder(), java.util.Map.of(41L, "BOX1")));
    }

    private CreateOrderDTO request() {
        CreateOrderDTO request = new CreateOrderDTO();
        request.setAddressId(23L);
        request.setParcelIds(List.of(41L));
        request.setChannelId(14L);
        var item = new HuoMcShipmentDetails.DeclarationItem("笔记本", "Notebook", BigDecimal.ONE,
                BigDecimal.ONE, BigDecimal.ONE, null, null, null, false, false, false, false, null, null, null, null);
        request.setDeclaration(new CustomerShippingDeclaration("USD", "USD",
                List.of(new CustomerShippingDeclaration.ParcelDeclaration(41L, List.of(item)))));
        return request;
    }

    private ReceiverAddress address(Long userId) {
        ReceiverAddress address = new ReceiverAddress();
        address.setId(23L);
        address.setUserId(userId);
        address.setName(" Recipient ");
        address.setPhone("+1 555 0100");
        address.setNation("us");
        address.setProvince("CA");
        address.setCity("Los Angeles");
        address.setCounty("Central");
        address.setAddress("10 Example Street");
        return address;
    }
}
