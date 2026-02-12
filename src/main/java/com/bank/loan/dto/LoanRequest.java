package com.bank.loan.dto;

import lombok.Data;
import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 贷款申请请求DTO
 * UCC层接收的前端请求参数
 * 
 * @author Bank System
 */
@Data
public class LoanRequest {
    
    /**
     * 贷款申请编号
     */
    @NotBlank(message = "贷款编号不能为空")
    @Size(max = 32, message = "贷款编号长度不能超过32位")
    private String loanId;
    
    /**
     * 客户编号
     */
    @NotBlank(message = "客户编号不能为空")
    private String customerId;
    
    /**
     * 贷款金额（元）
     */
    @NotNull(message = "贷款金额不能为空")
    @DecimalMin(value = "0.01", message = "贷款金额必须大于0")
    @DecimalMax(value = "999999999.99", message = "贷款金额超出限制")
    private BigDecimal amount;
    
    /**
     * 贷款类型
     * PERSONAL: 个人贷款
     * ENTERPRISE: 企业贷款
     * MORTGAGE: 抵押贷款
     */
    @NotBlank(message = "贷款类型不能为空")
    @Pattern(regexp = "^(PERSONAL|ENTERPRISE|MORTGAGE)$", message = "贷款类型必须是 PERSONAL, ENTERPRISE 或 MORTGAGE")
    private String loanType;
    
    /**
     * 贷款期限（月）
     */
    @NotNull(message = "贷款期限不能为空")
    @Min(value = 1, message = "贷款期限至少1个月")
    @Max(value = 360, message = "贷款期限最长360个月")
    private Integer term;
    
    /**
     * 还款方式
     * EQUAL_PRINCIPAL_INTEREST: 等额本息
     * EQUAL_PRINCIPAL: 等额本金
     * INTEREST_FIRST: 先息后本
     */
    @NotBlank(message = "还款方式不能为空")
    private String repaymentMethod;
    
    /**
     * 申请人姓名
     */
    @NotBlank(message = "申请人姓名不能为空")
    private String applicantName;
    
    /**
     * 身份证号
     */
    @NotBlank(message = "身份证号不能为空")
    @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idNo;
    
    /**
     * 手机号
     */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;
    
    /**
     * 申请用途
     */
    @Size(max = 500, message = "用途描述不能超过500字")
    private String purpose;
    
    /**
     * 是否使用优惠券
     */
    private Boolean useCoupon = false;
    
    /**
     * 优惠券ID
     */
    private String couponId;
    
    /**
     * 房产抵押信息（抵押贷款时必填）
     */
    private MortgageInfo mortgageInfo;
    
    /**
     * 企业信息（企业贷款时必填）
     */
    private EnterpriseInfo enterpriseInfo;
    
    /**
     * 房产抵押信息内部类
     */
    @Data
    public static class MortgageInfo {
        @NotBlank(message = "房产地址不能为空")
        private String propertyAddress;
        
        @NotNull(message = "房产估值不能为空")
        private BigDecimal propertyValue;
        
        @NotBlank(message = "房产证号不能为空")
        private String propertyCertNo;
    }
    
    /**
     * 企业信息内部类
     */
    @Data
    public static class EnterpriseInfo {
        @NotBlank(message = "企业名称不能为空")
        private String enterpriseName;
        
        @NotBlank(message = "统一社会信用代码不能为空")
        private String unifiedSocialCreditCode;
        
        @NotNull(message = "注册资本不能为空")
        private BigDecimal registeredCapital;
        
        @NotBlank(message = "企业类型不能为空")
        private String enterpriseType;
    }
}
