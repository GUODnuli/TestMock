package com.bank.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 还款响应DTO
 */
@Data
@Builder
public class RepayResponse {

    /** 响应代码：SUCCESS / ERROR / BUSINESS_ERROR */
    private String code;

    /** 响应消息 */
    private String message;

    /** 贷款编号 */
    private String loanId;

    /** 还款类型：NORMAL / OVERDUE / PREPAYMENT */
    private String repayType;

    /** 当期期数 */
    private Integer period;

    /** 应还本金 */
    private BigDecimal principal;

    /** 应还利息 */
    private BigDecimal interest;

    /** 罚息/违约金 */
    private BigDecimal penalty;

    /** 实际还款总额 */
    private BigDecimal totalRepaid;

    /** 贷款状态（还款后） */
    private String loanStatus;

    /** 剩余期数 */
    private Integer remainingPeriods;

    /** 还款时间 */
    private Date repayTime;

    public static RepayResponse error(String message) {
        return RepayResponse.builder()
                .code("ERROR")
                .message(message)
                .build();
    }

    public static RepayResponse businessError(String loanId, String message) {
        return RepayResponse.builder()
                .code("BUSINESS_ERROR")
                .message(message)
                .loanId(loanId)
                .build();
    }
}
