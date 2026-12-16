package com.warehouse.module.address.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "收件人地址请求")
public class AddressDTO {

    @Schema(description = "地址别名（如：家、公司）")
    @Size(max = 50, message = "地址别名最多 50 个字符")
    private String alias;

    @JsonAlias({"receiverName"})
    @NotBlank(message = "收件人姓名不能为空")
    @Schema(description = "收件人姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 100, message = "收件人姓名最多 100 个字符")
    private String name;

    @Schema(description = "公司名称")
    @Size(max = 200, message = "公司名称最多 200 个字符")
    private String company;

    @Schema(description = "联系人（默认与姓名相同）")
    @Size(max = 50, message = "联系人最多 50 个字符")
    private String linker;

    @JsonAlias({"receiverPhone"})
    @Schema(description = "手机号")
    @Size(max = 40, message = "收件电话最多 40 个字符")
    private String mobile;

    @Schema(description = "固定电话")
    @Size(max = 40, message = "固定电话最多 40 个字符")
    private String phone;

    @Schema(description = "邮箱")
    @Size(max = 100, message = "邮箱最多 100 个字符")
    @Email(message = "邮箱格式不正确")
    private String email;

    @JsonAlias({"receiverNation"})
    @NotBlank(message = "收件国家代码不能为空")
    @Schema(description = "收件国家代码（万国邮联2位大写，如US/RU/GB）", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 4, message = "国家码最多 4 个字符")
    private String nation;

    @JsonAlias({"receiverProvince"})
    @Schema(description = "省/州，按目的地填写")
    @Size(max = 100, message = "省州最多 100 个字符")
    private String province;

    @JsonAlias({"receiverCity"})
    @NotBlank(message = "城市不能为空")
    @Schema(description = "城市", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 100, message = "城市最多 100 个字符")
    private String city;

    @JsonAlias({"receiverDistrict"})
    @Schema(description = "区/县")
    @Size(max = 100, message = "区县最多 100 个字符")
    private String county;

    @JsonAlias({"receiverAddress"})
    @NotBlank(message = "详细地址不能为空")
    @Schema(description = "详细地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 200, message = "详细地址最多 200 个字符")
    private String address;

    @JsonAlias({"receiverPostCode"})
    @Schema(description = "邮政编码")
    @Size(max = 20, message = "邮编最多 20 个字符")
    private String postCode;

    @JsonAlias({"receiverPassport"})
    @Schema(description = "收件人税号（巴西CPF/欧盟VAT等）")
    @Size(max = 50, message = "收件税号最多 50 个字符")
    private String taxId;

    @Schema(description = "是否设为默认：0=否，1=是")
    private Object isDefault;
}
