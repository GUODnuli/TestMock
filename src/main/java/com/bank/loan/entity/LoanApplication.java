package com.bank.loan.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 贷款申请表实体类
 * 对应数据库表 LOAN_APPLICATION
 * 
 * @author Bank System
 */
@Data
public class LoanApplication {
    
    /**
     * 贷款申请编号（主键）
     */
    private String loanId;
    
    /**
     * 客户编号
     */
    private String customerId;
    
    /**
     * 贷款金额
     */
    private BigDecimal amount;
    
    /**
     * 贷款类型
     * PERSONAL: 个人贷款
     * ENTERPRISE: 企业贷款
     * MORTGAGE: 抵押贷款
     */
    private String loanType;
    
    /**
     * 贷款期限（月）
     */
    private Integer term;
    
    /**
     * 还款方式
     */
    private String repaymentMethod;
    
    /**
     * 申请状态
     */
    private String status;
    
    /**
     * 申请人姓名
     */
    private String applicantName;
    
    /**
     * 身份证号
     */
    private String idNo;
    
    /**
     * 手机号
     */
    private String mobile;
    
    /**
     * 申请用途
     */
    private String purpose;
    
    /**
     * 贷款利率（年化）
     */
    private BigDecimal interestRate;
    
    /**
     * 总利息
     */
    private BigDecimal totalInterest;
    
    /**
     * 每月还款额
     */
    private BigDecimal monthlyPayment;
    
    /**
     * 是否使用优惠券
     */
    private Boolean useCoupon;
    
    /**
     * 优惠券ID
     */
    private String couponId;
    
    /**
     * 优惠券折扣率
     */
    private BigDecimal couponDiscountRate;
    
    /**
     * 房产抵押信息（JSON格式存储）
     */
    private String mortgageInfoJson;
    
    /**
     * 企业信息（JSON格式存储）
     */
    private String enterpriseInfoJson;
    
    /**
     * 风险等级
     * LOW: 低风险
     * MEDIUM: 中风险
     * HIGH: 高风险
     */
    private String riskLevel;
    
    /**
     * 风控评分
     */
    private Integer riskScore;
    
    /**
     * 审核人ID
     */
    private String reviewerId;
    
    /**
     * 审核意见
     */
    private String reviewComment;
    
    /**
     * 审核时间
     */
    private Date reviewTime;
    
    /**
     * 创建时间
     */
    private Date createTime;
    
    /**
     * 更新时间
     */
    private Date updateTime;
    
    /**
     * 创建人
     */
    private String createBy;
    
    /**
     * 更新人
     */
    private String updateBy;
    
    /**
     * 版本号（乐观锁）
     */
    private Integer version;
    
    /**
     * 是否删除
     */
    private Boolean deleted;
}
