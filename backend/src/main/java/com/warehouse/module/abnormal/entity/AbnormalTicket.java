package com.warehouse.module.abnormal.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("abnormal_ticket")
@Schema(description = "异常件工单")
public class AbnormalTicket {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "工单号（AB+时间戳+随机4位）")
    private String ticketNo;

    @Schema(description = "关联包裹ID")
    private Long parcelId;

    @Schema(description = "关联集运订单号（可为空）")
    private String orderNo;

    @Schema(description = "问题类型，参见字典 ABNORMAL_TYPE")
    private String abnormalType;

    @Schema(description = "问题详细描述")
    private String description;

    @Schema(description = "状态：0=待处理,1=客户确认中,2=已处理,3=已退件,4=已销单")
    private Integer status;

    @Schema(description = "客户处置方式：RESEND=重新发送,ABANDON=放弃,RETURN=退回")
    private String customerAction;

    @Schema(description = "处理结果说明")
    private String resolution;

    @Schema(description = "处理操作员ID")
    private Long handlerId;

    @Schema(description = "处理完成时间")
    private LocalDateTime resolvedAt;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static class Status {
        public static final int PENDING      = 0;
        public static final int WAITING_CONFIRM = 1;
        public static final int RESOLVED     = 2;
        public static final int RETURNED     = 3;
        public static final int CANCELLED    = 4;
    }

    public static class CustomerAction {
        public static final String RESEND  = "RESEND";
        public static final String ABANDON = "ABANDON";
        public static final String RETURN  = "RETURN";
    }
}
