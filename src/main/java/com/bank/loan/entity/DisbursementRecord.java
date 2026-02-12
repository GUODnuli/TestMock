package com.bank.loan.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 放款记录实体类
 * 对应数据库表 DISBURSEMENT_RECORD
 */
@Data
public class DisbursementRecord {

    /** 放款记录编号（主键） */
    private String recordId;

    /** 贷款编号 */
    private String loanId;

    /** 放款金额 */
    private BigDecimal amount;

    /** 手续费 */
    private BigDecimal fee;

    /** 目标账户 */
    private String targetAccount;

    /** 状态：SUCCESS / FAILED */
    private String status;

    /** 外呼流水号 */
    private String transferRef;

    /** 失败原因 */
    private String failureReason;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}
