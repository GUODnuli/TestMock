package com.bank.loan.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

/**
 * 还款请求DTO
 */
@Data
public class RepayRequest {

    /** 贷款编号 */
    @NotBlank(message = "贷款编号不能为空")
    private String loanId;

    /** 是否提前还款（默认false） */
    private Boolean prepayment = false;
}
