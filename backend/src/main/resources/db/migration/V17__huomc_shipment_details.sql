ALTER TABLE pack_order
    ADD COLUMN huomc_shipment_details JSON NULL COMMENT '报价确认时保存的货满舱收件和申报资料';
