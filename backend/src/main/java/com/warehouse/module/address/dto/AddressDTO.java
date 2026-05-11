package com.warehouse.module.address.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "收件人地址请求")
public class AddressDTO {

    @Schema(description = "地址别名（如：家、公司）")
    private String alias;

    @JsonAlias({"receiverName"})
    @NotBlank(message = "收件人姓名不能为空")
    @Schema(description = "收件人姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "公司名称")
    private String company;

    @Schema(description = "联系人（默认与姓名相同）")
    private String linker;

    @JsonAlias({"receiverPhone"})
    @Schema(description = "手机号")
    private String mobile;

    @Schema(description = "固定电话")
    private String phone;

    @Schema(description = "邮箱")
    private String email;

    @JsonAlias({"receiverNation"})
    @NotBlank(message = "收件国家代码不能为空")
    @Schema(description = "收件国家代码（万国邮联2位大写，如US/RU/GB）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nation;

    @JsonAlias({"receiverProvince"})
    @NotBlank(message = "省/州不能为空")
    @Schema(description = "省/州", requiredMode = Schema.RequiredMode.REQUIRED)
    private String province;

    @JsonAlias({"receiverCity"})
    @NotBlank(message = "城市不能为空")
    @Schema(description = "城市", requiredMode = Schema.RequiredMode.REQUIRED)
    private String city;

    @Schema(description = "区/县")
    private String county;

    @JsonAlias({"receiverAddress"})
    @NotBlank(message = "详细地址不能为空")
    @Schema(description = "详细地址", requiredMode = Schema.RequiredMode.REQUIRED)
    private String address;

    @JsonAlias({"receiverPostCode"})
    @Schema(description = "邮政编码")
    private String postCode;

    @JsonAlias({"receiverPassport"})
    @Schema(description = "收件人税号（巴西CPF/欧盟VAT等）")
    private String taxId;

    @Schema(description = "是否设为默认：0=否，1=是")
    private Object isDefault;

    @AssertTrue(message = "联系电话不能为空")
    public boolean isContactValid() {
        return (mobile != null && !mobile.isBlank()) || (phone != null && !phone.isBlank());
    }
}
