package com.bank.loan.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 贷款响应DTO
 * UCC层返回给前端的响应数据
 * 
 * @author Bank System
 */
@Data
@Builder
public class LoanResponse {
    
    /**
     * 响应代码
     * SUCCESS: 成功
     * ERROR: 系统错误
     * VALIDATION_ERROR: 参数校验失败
     * BUSINESS_ERROR: 业务规则校验失败
     */
    private String code;
    
    /**
     * 响应消息
     */
    private String message;
    
    /**
     * 贷款申请编号
     */
    private String loanId;
    
    /**
     * 申请状态
     * PENDING: 待处理
     * PENDING_REVIEW: 待风控审核（金额>100万）
     * AUTO_APPROVED: 自动审批通过（金额<=100万）
     * APPROVED: 审批通过
     * REJECTED: 已拒绝
     * CANCELLED: 已取消
     */
    private String status;
    
    /**
     * 是否需要人工审核
     */
    private Boolean reviewRequired;
    
    /**
     * 审批金额（可能与申请金额不同）
     */
    private BigDecimal approvedAmount;
    
    /**
     * 贷款利率（年化%）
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
     * 申请时间
     */
    private Date applyTime;
    
    /**
     * 预计放款时间
     */
    private Date estimatedLendingTime;
    
    /**
     * 拒绝原因（如被拒绝）
     */
    private String rejectReason;
    
    /**
     * 风控审核意见
     */
    private String reviewComment;
    
    /**
     * 优惠券折扣信息
     */
    private CouponDiscount couponDiscount;
    
    @Data
    @Builder
    public static class CouponDiscount {
        private String couponId;
        private String couponName;
        private BigDecimal discountRate;
        private BigDecimal savedInterest;
    }
    
    // 快捷构建方法
    public static LoanResponse success(String loanId, String status) {
        return LoanResponse.builder()
                .code("SUCCESS")
                .message("操作成功")
                .loanId(loanId)
                .status(status)
                .build();
    }
    
    public static LoanResponse error(String message) {
        return LoanResponse.builder()
                .code("ERROR")
                .message(message)
                .build();
    }
    
    public static LoanResponse validationError(String message) {
        return LoanResponse.builder()
                .code("VALIDATION_ERROR")
                .message(message)
                .build();
    }
}
