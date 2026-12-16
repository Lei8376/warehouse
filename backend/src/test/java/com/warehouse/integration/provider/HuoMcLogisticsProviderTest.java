package com.warehouse.integration.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import com.warehouse.common.BusinessException;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderBox;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HuoMcLogisticsProviderTest {

    @Test
    void mapsTwoDeclarationsToOnePhysicalBoxAndUsesConfirmedRecipient() throws Exception {
        PackOrder order = new PackOrder();
        order.setOrderNo("WH-TEST-1");
        order.setActualWeight(new BigDecimal("3.425"));
        order.setLengthCm(new BigDecimal("32.46"));
        order.setWidthCm(new BigDecimal("24.00"));
        order.setHeightCm(new BigDecimal("14.00"));

        PackOrderBox box = new PackOrderBox();
        box.setBoxNo("WH-TEST-1-1");
        box.setActualWeight(new BigDecimal("8.0"));

        LogisticsChannel channel = new LogisticsChannel();
        channel.setHuomcProductCode("TEST-PRODUCT");
        var details = new HuoMcShipmentDetails("Confirmed Recipient", "1234567890", "US",
                "CA", "Los Angeles", "Central", "90001", "Snapshot address", "USD", "CNY",
                List.of(
                        item("玩具", "Toy", "2.50", "1.250"),
                        item("衣物", "Clothes", "1", "2.500")));
        ObjectMapper mapper = new ObjectMapper();
        var restored = HuoMcShipmentDetails.read(mapper, details.write(mapper));
        assertEquals(details, restored);

        var json = mapper.readTree(mapper.writeValueAsString(HuoMcLogisticsProvider.buildRequest(order, channel, List.of(box), restored)));
        assertEquals("TEST-PRODUCT", json.path("productCode").asText());
        assertEquals("WH-TEST-1", json.path("shipperHawbCode").asText());
        assertEquals("WPX", json.path("cargoTypeCode").asText());
        assertEquals("CNY", json.path("declaredInvoiceCurrencyCode").asText());
        assertEquals("US", json.at("/consigneeInfo/consigneeCountryCode").asText());
        assertEquals("Central", json.at("/consigneeInfo/consigneeDistrict").asText());
        assertEquals("Snapshot address", json.at("/consigneeInfo/consigneeAddress1").asText());
        assertFalse(json.has("shipperInfo"));

        var invoices = json.path("boxInvoiceList");
        assertEquals(2, invoices.size());
        for (var invoice : invoices) {
            assertEquals("WH-TEST-1-1", invoice.path("boxNo").asText());
            assertEquals(3.425, invoice.path("grossWeight").asDouble());
            assertEquals(32.5, invoice.path("length").asDouble());
        }
        assertEquals(2.5, invoices.get(0).path("quantity").asDouble());
        assertEquals(3.125, invoices.get(0).path("toTalPrice").asDouble());
        assertEquals("Clothes", invoices.get(1).path("enName").asText());
    }

    @Test
    void keepsPhysicalMeasurementsSeparateAndRejectsMissingBoxDeclarations() {
        PackOrder order = new PackOrder();
        order.setOrderNo("WH-TWO-BOXES");
        LogisticsChannel channel = new LogisticsChannel();
        channel.setHuomcProductCode("TEST-PRODUCT");
        PackOrderBox first = box("WH-TWO-BOXES-1", "1.625");
        PackOrderBox second = box("WH-TWO-BOXES-2", "2.125");

        var request = HuoMcLogisticsProvider.buildRequest(order, channel, List.of(first, second),
                details(List.of(itemForBox(first.getBoxNo()), itemForBox(second.getBoxNo()))));
        assertEquals(first.getBoxNo(), request.getBoxInvoiceList().get(0).getBoxNo());
        assertEquals(second.getBoxNo(), request.getBoxInvoiceList().get(1).getBoxNo());
        assertEquals(1.625, request.getBoxInvoiceList().get(0).getGrossWeight());
        assertEquals(2.125, request.getBoxInvoiceList().get(1).getGrossWeight());
        assertThrows(BusinessException.class, () -> HuoMcLogisticsProvider.buildRequest(order, channel,
                List.of(first, second), details(List.of(itemForBox(first.getBoxNo())))));
    }

    private PackOrderBox box(String no, String sealedWeight) {
        PackOrderBox box = new PackOrderBox();
        box.setBoxNo(no);
        box.setSealedWeight(new BigDecimal(sealedWeight));
        box.setActualWeight(new BigDecimal("9.9"));
        return box;
    }

    private HuoMcShipmentDetails details(List<HuoMcShipmentDetails.DeclarationItem> items) {
        return new HuoMcShipmentDetails("Receiver", "15550100", "US", null, null, null,
                null, "Example Street", "USD", null, items);
    }

    private HuoMcShipmentDetails.DeclarationItem itemForBox(String boxNo) {
        return new HuoMcShipmentDetails.DeclarationItem("玩具", "Toy", BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE, null, null, null, false, false, false, false, null, null, null, boxNo);
    }

    private HuoMcShipmentDetails.DeclarationItem item(String cnName, String enName, String quantity, String unitPrice) {
        return new HuoMcShipmentDetails.DeclarationItem(cnName, enName, new BigDecimal(quantity),
                new BigDecimal(unitPrice), BigDecimal.ONE, null, null, null, false, false, false, false, null, null, null, null);
    }
}
