ALTER TABLE pack_order_item
    ADD COLUMN pick_weight DECIMAL(10,3) NULL COMMENT '拣货复称实重（kg）' AFTER item_weight;
