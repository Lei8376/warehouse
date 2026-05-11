-- ========================================================
-- V4: parcel_item 表新增货满舱必填安检字段
--     finance_ledger 表新增费用分项字段（防对账截断）
-- ========================================================

-- parcel_item 补充货满舱 BoxInvoiceList 对应字段
ALTER TABLE parcel_item
    ADD COLUMN total_price        DECIMAL(12,2)  NULL COMMENT '申报总价（= 单价 × 数量，货满舱 ToTalPrice 必填）' AFTER cost,
    ADD COLUMN is_battery         TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '是否带电（货满舱 IsBattery，影响航空安检）' AFTER total_price,
    ADD COLUMN is_magnet          TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '是否带磁（货满舱 IsMagnet）' AFTER is_battery,
    ADD COLUMN is_liquid          TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '是否液体（货满舱 IsLiquid）' AFTER is_magnet,
    ADD COLUMN is_powder          TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '是否粉末（货满舱 IsPowder）' AFTER is_liquid,
    ADD COLUMN battery_description VARCHAR(200)  NULL COMMENT '电池描述（is_battery=1 时填写）' AFTER is_powder,
    ADD COLUMN image_url          VARCHAR(500)   NULL COMMENT '商品图片URL' AFTER battery_description,
    ADD COLUMN material           VARCHAR(150)   NULL COMMENT '材质' AFTER image_url,
    ADD COLUMN brand              VARCHAR(150)   NULL COMMENT '品牌' AFTER material,
    ADD COLUMN spec               VARCHAR(150)   NULL COMMENT '规格' AFTER brand,
    ADD COLUMN asin_code          VARCHAR(150)   NULL COMMENT 'ASIN 编码（亚马逊）' AFTER spec,
    ADD COLUMN origin_country_code VARCHAR(10)   NOT NULL DEFAULT 'CN' COMMENT '原产国代码' AFTER asin_code,
    ADD COLUMN box_no             VARCHAR(50)    NULL COMMENT '发货箱号（发货时自动赋值：orderNo-序号）' AFTER origin_country_code;

-- finance_ledger 补充费用分项字段（防止货满舱附加费数据截断）
ALTER TABLE finance_ledger
    ADD COLUMN provider_waybill_no VARCHAR(100)  NULL COMMENT '货满舱供应商运单号（serverHawbCode，用于对账）' AFTER settle_time,
    ADD COLUMN charge_weight       DECIMAL(8,3)  NULL COMMENT '供应商计费重量（KG，货满舱 chargeValue）' AFTER provider_waybill_no,
    ADD COLUMN fuel_surcharge      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '燃油附加费（货满舱 otherFee 分项）' AFTER charge_weight,
    ADD COLUMN remote_surcharge    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '偏远地区附加费' AFTER fuel_surcharge,
    ADD COLUMN other_fee_detail    TEXT          NULL COMMENT '其他附加费明细 JSON 快照（防止对账差异）' AFTER remote_surcharge;
