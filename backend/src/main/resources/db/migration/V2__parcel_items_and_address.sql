-- =============================================
-- 集运平台数据库 V2 补丁
-- 新增：包裹商品明细表、收件人地址簿表
-- 扩展：包裹表收件人快照字段、清关字段
--       物流渠道表中国邮政对接字段
--       发货表面单Base64字段
-- =============================================

USE warehouse_db;

-- -----------------------------------------------
-- 新增：包裹商品明细表（对应中国邮政 cargo 节点）
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS parcel_item (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'ID',
    parcel_id           BIGINT          NOT NULL                COMMENT '包裹ID',
    cargo_name          VARCHAR(100)    NOT NULL                COMMENT '商品中文名称',
    cargo_name_en       VARCHAR(100)    NOT NULL                COMMENT '商品英文名称（邮政接口必填）',
    cargo_type_name     VARCHAR(100)                            COMMENT '商品类型中文名称',
    cargo_type_name_en  VARCHAR(100)                            COMMENT '商品类型英文名称',
    cargo_origin_name   VARCHAR(50)     NOT NULL DEFAULT 'CN'   COMMENT '商品产地（默认CN）',
    cargo_serial        VARCHAR(50)                             COMMENT 'HS税号（海关商品编码）',
    cargo_quantity      INT             NOT NULL DEFAULT 1      COMMENT '商品数量',
    cargo_value         DECIMAL(12,2)   NOT NULL                COMMENT '商品单价（美元）',
    cost                DECIMAL(12,2)                           COMMENT '申报价值（美元，默认与单价相同）',
    cargo_currency      VARCHAR(10)     NOT NULL DEFAULT 'USD'  COMMENT '商品申报币制',
    carogo_weight       INT                                     COMMENT '商品重量（克）',
    cargo_description   VARCHAR(500)                            COMMENT '商品描述/内件成分（国际邮件必填）',
    unit                VARCHAR(20)     NOT NULL DEFAULT '个'   COMMENT '计量单位',
    intemsize           VARCHAR(50)                             COMMENT '内件规格',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_parcel_id (parcel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='包裹商品明细表（用于清关申报）';

-- -----------------------------------------------
-- 新增：收件人地址簿表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS receiver_address (
    id          BIGINT          NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    user_id     BIGINT          NOT NULL                COMMENT '归属用户ID',
    alias       VARCHAR(50)                             COMMENT '地址别名（如：家、公司）',
    name        VARCHAR(200)    NOT NULL                COMMENT '收件人姓名（邮政name字段）',
    company     VARCHAR(200)                            COMMENT '收件人公司',
    linker      VARCHAR(50)                             COMMENT '联系人',
    mobile      VARCHAR(20)                             COMMENT '手机号',
    phone       VARCHAR(20)                             COMMENT '固定电话（含区号）',
    email       VARCHAR(100)                            COMMENT '邮箱',
    nation      VARCHAR(10)     NOT NULL                COMMENT '收件国家代码（万国邮联2位，如US/RU）',
    province    VARCHAR(100)    NOT NULL                COMMENT '省/州',
    city        VARCHAR(100)    NOT NULL                COMMENT '城市',
    county      VARCHAR(100)                            COMMENT '区/县',
    address     VARCHAR(500)    NOT NULL                COMMENT '详细地址',
    post_code   VARCHAR(20)                             COMMENT '邮政编码',
    tax_id      VARCHAR(50)                             COMMENT '收件人税号（巴西CPF/欧盟VAT等）',
    is_default  TINYINT         NOT NULL DEFAULT 0      COMMENT '是否默认：0=否，1=是',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_is_default (is_default)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收件人地址簿';

-- -----------------------------------------------
-- 扩展：包裹表 - 增加收件人快照字段和清关申报字段
-- -----------------------------------------------
ALTER TABLE parcel
    ADD COLUMN receiver_name        VARCHAR(200)    COMMENT '收件人姓名（预报时快照，不随地址修改变化）' AFTER remark,
    ADD COLUMN receiver_company     VARCHAR(200)    COMMENT '收件人公司' AFTER receiver_name,
    ADD COLUMN receiver_linker      VARCHAR(50)     COMMENT '收件人联系人' AFTER receiver_company,
    ADD COLUMN receiver_mobile      VARCHAR(20)     COMMENT '收件人手机号' AFTER receiver_linker,
    ADD COLUMN receiver_phone       VARCHAR(20)     COMMENT '收件人固话' AFTER receiver_mobile,
    ADD COLUMN receiver_email       VARCHAR(100)    COMMENT '收件人邮箱' AFTER receiver_phone,
    ADD COLUMN receiver_nation      VARCHAR(10)     COMMENT '目的国代码（万国邮联2位）' AFTER receiver_email,
    ADD COLUMN receiver_province    VARCHAR(100)    COMMENT '目的省/州' AFTER receiver_nation,
    ADD COLUMN receiver_city        VARCHAR(100)    COMMENT '目的城市' AFTER receiver_province,
    ADD COLUMN receiver_county      VARCHAR(100)    COMMENT '目的区/县' AFTER receiver_city,
    ADD COLUMN receiver_address     VARCHAR(500)    COMMENT '目的详细地址' AFTER receiver_county,
    ADD COLUMN receiver_post_code   VARCHAR(20)     COMMENT '目的邮编' AFTER receiver_address,
    ADD COLUMN receiver_tax_id      VARCHAR(50)     COMMENT '收件人税号' AFTER receiver_post_code,
    ADD COLUMN battery_flag         TINYINT         NOT NULL DEFAULT 0  COMMENT '是否有电池：0=无，1=有' AFTER receiver_tax_id,
    ADD COLUMN mail_flag            TINYINT         NOT NULL DEFAULT 0  COMMENT '邮件类型：0=gift,1=商品,2=样品,3=文件' AFTER battery_flag,
    ADD COLUMN prepayment_of_vat    VARCHAR(10)     COMMENT '预缴增值税方式：0=IOSS,1=no-IOSS,2=other' AFTER mail_flag,
    ADD COLUMN valuable_flag        TINYINT         NOT NULL DEFAULT 0  COMMENT '贵重品标识：0=无，1=有' AFTER prepayment_of_vat,
    ADD COLUMN undelivery_option    TINYINT         NOT NULL DEFAULT 2  COMMENT '不可投递时处理：1=放弃,2=退回,3=改投' AFTER valuable_flag,
    ADD COLUMN declare_source       VARCHAR(10)     NOT NULL DEFAULT '2' COMMENT '申报信息来源：1=个人,2=企业' AFTER undelivery_option,
    ADD COLUMN declare_type         VARCHAR(10)     NOT NULL DEFAULT '1' COMMENT '申报类别：1=物品,2=货物' AFTER declare_source,
    ADD COLUMN declare_curr_code    VARCHAR(10)     NOT NULL DEFAULT 'USD' COMMENT '申报币制代码' AFTER declare_type;

-- -----------------------------------------------
-- 扩展：物流渠道表 - 增加中国邮政对接字段
-- -----------------------------------------------
ALTER TABLE logistics_channel
    ADD COLUMN provider_type        VARCHAR(30)     NOT NULL DEFAULT 'MANUAL'  COMMENT '渠道供应商类型：CHINA_POST=中国邮政，MANUAL=手工' AFTER sort_order,
    ADD COLUMN post_biz_product_no  VARCHAR(20)     COMMENT '中邮业务产品代码（如001=E邮宝，002=挂号小包）' AFTER provider_type,
    ADD COLUMN post_mail_type       VARCHAR(30)     COMMENT '中邮电商标识（对接时由中邮API注册）' AFTER post_biz_product_no,
    ADD COLUMN post_ec_company_id   VARCHAR(30)     COMMENT '中邮协议客户号（ecCompanyId）' AFTER post_mail_type,
    ADD COLUMN post_api_secret      VARCHAR(100)    COMMENT '中邮API密钥（MD5签名密钥，加密存储）' AFTER post_ec_company_id,
    ADD COLUMN post_wh_code         VARCHAR(50)     COMMENT '中邮揽收机构编号（wh_code）' AFTER post_api_secret,
    ADD COLUMN transfer_type        VARCHAR(10)     COMMENT '交通方式：HK=航空，SLL=水陆路' AFTER post_wh_code,
    ADD COLUMN max_weight_kg        DECIMAL(8,3)    COMMENT '最大重量限制（kg）' AFTER transfer_type,
    ADD COLUMN max_volume_size      DECIMAL(12,2)   COMMENT '最大材积限制（cm³）' AFTER max_weight_kg,
    ADD COLUMN supported_nations    TEXT            COMMENT '支持目的地国家列表（JSON数组，如["US","RU"]）' AFTER max_volume_size;

-- -----------------------------------------------
-- 扩展：发货表 - 增加面单Base64字段
-- -----------------------------------------------
ALTER TABLE shipment
    ADD COLUMN label_base64 MEDIUMTEXT COMMENT '面单PDF Base64内容（邮政接口返回）' AFTER label_url;

-- 索引优化
CREATE INDEX idx_parcel_receiver_nation ON parcel (receiver_nation);
CREATE INDEX idx_receiver_address_nation ON receiver_address (nation);
