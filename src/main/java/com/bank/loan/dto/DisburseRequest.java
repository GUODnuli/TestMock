package com.bank.loan.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

/**
 * 放款请求DTO
 */
@Data
public class DisburseRequest {

    /** 贷款编号 */
    @NotBlank(message = "贷款编号不能为空")
    private String loanId;

    /** 目标收款账户 */
    @NotBlank(message = "目标账户不能为空")
    private String targetAccount;
}
