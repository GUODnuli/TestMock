package com.bank.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 放款响应DTO
 */
@Data
@Builder
public class DisburseResponse {

    /** 响应代码：SUCCESS / ERROR / BUSINESS_ERROR */
    private String code;

    /** 响应消息 */
    private String message;

    /** 贷款编号 */
    private String loanId;

    /** 放款记录编号 */
    private String recordId;

    /** 放款金额 */
    private BigDecimal amount;

    /** 手续费 */
    private BigDecimal fee;

    /** 放款状态：DISBURSED / DISBURSE_FAILED */
    private String disburseStatus;

    /** 外呼流水号 */
    private String transferRef;

    /** 失败原因（外呼失败时） */
    private String failureReason;

    /** 放款时间 */
    private Date disburseTime;

    public static DisburseResponse error(String message) {
        return DisburseResponse.builder()
                .code("ERROR")
                .message(message)
                .build();
    }

    public static DisburseResponse businessError(String loanId, String message) {
        return DisburseResponse.builder()
                .code("BUSINESS_ERROR")
                .message(message)
                .loanId(loanId)
                .build();
    }
}
