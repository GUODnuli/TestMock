package com.bank.loan.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 还款计划实体类
 * 对应数据库表 REPAYMENT_SCHEDULE
 */
@Data
public class RepaymentSchedule {

    /** 还款计划编号（主键） */
    private String scheduleId;

    /** 贷款编号 */
    private String loanId;

    /** 期数（第几期） */
    private Integer period;

    /** 本期应还本金 */
    private BigDecimal principal;

    /** 本期应还利息 */
    private BigDecimal interest;

    /** 本期应还总额 */
    private BigDecimal totalAmount;

    /** 罚息/违约金 */
    private BigDecimal penalty;

    /** 到期日 */
    private Date dueDate;

    /** 状态：PENDING / PAID / OVERDUE */
    private String status;

    /** 实际还款时间 */
    private Date payTime;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}
