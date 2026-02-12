package com.bank.loan.service;

import com.bank.loan.dto.LoanRequest;
import com.bank.loan.dto.LoanResponse;
import com.bank.loan.entity.LoanApplication;
import com.bank.loan.external.CreditService;
import com.bank.loan.mapper.LoanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 贷款服务（BS层）
 * 业务服务层，处理核心业务逻辑
 * 
 * @author Bank System
 * @version 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanMapper loanMapper;
    private final CreditService creditService;

    // 风险阈值常量
    private static final BigDecimal RISK_AMOUNT_THRESHOLD = new BigDecimal("1000000"); // 100万元
    private static final BigDecimal BASE_INTEREST_RATE = new BigDecimal("8.64"); // 基础利率8.64%
    private static final BigDecimal FLOOR_INTEREST_RATE = new BigDecimal("2.0"); // 利率兜底2.0%
    private static final Integer AUTO_APPROVE_MAX_TERM = 36; // 自动审批最大期限

    /**
     * 提交贷款申请
     * 核心业务逻辑，包含多个分支判断
     * 
     * @param request 申请请求
     * @return 申请结果
     */
    @Transactional(rollbackFor = Exception.class)
    public LoanResponse submitApplication(LoanRequest request) {
        String loanId = request.getLoanId();
        log.info("[BS] 开始处理贷款申请，loanId={}", loanId);
        
        // 1. 检查贷款是否已存在
        LoanApplication existing = loanMapper.selectById(loanId);
        if (existing != null) {
            log.warn("[BS] 贷款申请已存在，loanId={}", loanId);
            throw new IllegalArgumentException("贷款申请已存在");
        }
        
        // 2. 查询客户信用评分（调用外部服务）
        Integer creditScore = creditService.queryCreditScore(request.getIdNo());
        log.info("[BS] 客户信用评分查询完成，loanId={}, creditScore={}", loanId, creditScore);
        
        // 3. 根据信用评分判断风险等级（分支1：信用评分判断）
        String riskLevel;
        if (creditScore >= 750) {
            riskLevel = "LOW";
        } else if (creditScore >= 600) {
            riskLevel = "MEDIUM";
        } else {
            riskLevel = "HIGH";
        }
        log.info("[BS] 风险等级判定，loanId={}, riskLevel={}", loanId, riskLevel);
        
        // 4. 高风险客户拒绝（分支2：风险控制）
        if ("HIGH".equals(riskLevel)) {
            log.warn("[BS] 高风险客户，自动拒绝，loanId={}", loanId);
            return buildRejectedResponse(loanId, "信用评分不足，无法申请贷款");
        }
        
        // 5. 计算利率（分支3：优惠券判断）
        BigDecimal interestRate = calculateInterestRate(request, riskLevel);
        log.info("[BS] 利率计算完成，loanId={}, interestRate={}", loanId, interestRate);
        
        // 6. 计算还款计划
        BigDecimal monthlyPayment = calculateMonthlyPayment(
                request.getAmount(), 
                interestRate, 
                request.getTerm(),
                request.getRepaymentMethod()
        );
        
        // 7. 判断是否自动审批（分支4：金额阈值判断 - 核心分支）
        boolean needReview = false;
        String status;
        
        if (request.getAmount().compareTo(RISK_AMOUNT_THRESHOLD) > 0) {
            // 金额超过100万，需要风控审核
            needReview = true;
            status = "PENDING_REVIEW";
            log.info("[BS] 大额贷款，需要风控审核，loanId={}, amount={}", loanId, request.getAmount());
        } else {
            // 金额不超过100万，自动审批
            if ("LOW".equals(riskLevel) && request.getTerm() <= AUTO_APPROVE_MAX_TERM) {
                status = "AUTO_APPROVED";
                log.info("[BS] 自动审批通过，loanId={}", loanId);
            } else {
                needReview = true;
                status = "PENDING_REVIEW";
                log.info("[BS] 需要人工审核，loanId={}, riskLevel={}", loanId, riskLevel);
            }
        }
        
        // 8. 根据贷款类型进行额外检查（分支5：贷款类型判断）
        if ("MORTGAGE".equals(request.getLoanType())) {
            // 抵押贷款需要验证抵押物价值
            if (request.getMortgageInfo() == null || 
                request.getMortgageInfo().getPropertyValue() == null) {
                throw new IllegalArgumentException("抵押贷款必须提供抵押物信息");
            }
            BigDecimal propertyValue = request.getMortgageInfo().getPropertyValue();
            // 抵押率检查（贷款金额不能超过抵押物价值的70%）
            BigDecimal maxLoanAmount = propertyValue.multiply(new BigDecimal("0.7"));
            if (request.getAmount().compareTo(maxLoanAmount) > 0) {
                log.warn("[BS] 抵押物价值不足，loanId={}, propertyValue={}, maxLoanAmount={}", 
                        loanId, propertyValue, maxLoanAmount);
                return buildRejectedResponse(loanId, "抵押物价值不足以支持申请金额");
            }
        } else if ("ENTERPRISE".equals(request.getLoanType())) {
            // 企业贷款需要额外验证
            if (request.getEnterpriseInfo() == null) {
                throw new IllegalArgumentException("企业贷款必须提供企业信息");
            }
            // 注册资本检查
            BigDecimal registeredCapital = request.getEnterpriseInfo().getRegisteredCapital();
            if (registeredCapital.compareTo(new BigDecimal("1000000")) < 0) {
                log.warn("[BS] 企业注册资本不足，loanId={}", loanId);
                needReview = true;
                status = "PENDING_REVIEW";
            }
        }
        
        // 9. 构建实体并保存（DAO层）
        LoanApplication application = buildLoanApplication(request, status, riskLevel, creditScore, interestRate, monthlyPayment);
        loanMapper.insert(application);
        
        log.info("[BS] 贷款申请处理完成，loanId={}, status={}", loanId, status);
        
        // 10. 构建响应
        return LoanResponse.builder()
                .code("SUCCESS")
                .message(needReview ? "申请已提交，等待风控审核" : "申请成功")
                .loanId(loanId)
                .status(status)
                .reviewRequired(needReview)
                .interestRate(interestRate)
                .monthlyPayment(monthlyPayment)
                .applyTime(new Date())
                .build();
    }

    /**
     * 查询贷款详情
     * 
     * @param loanId 贷款编号
     * @return 贷款详情
     */
    public LoanResponse queryLoanDetail(String loanId) {
        LoanApplication application = loanMapper.selectById(loanId);
        
        if (application == null) {
            return LoanResponse.error("贷款记录不存在");
        }
        
        return convertToResponse(application);
    }

    /**
     * 更新贷款状态
     * 
     * @param loanId 贷款编号
     * @param status 新状态
     * @param operatorId 操作员ID
     * @param comment 备注
     * @return 更新结果
     */
    @Transactional(rollbackFor = Exception.class)
    public LoanResponse updateLoanStatus(String loanId, String status, String operatorId, String comment) {
        LoanApplication application = loanMapper.selectById(loanId);
        
        if (application == null) {
            return LoanResponse.error("贷款记录不存在");
        }
        
        // 状态流转校验（分支6：状态机判断）
        String currentStatus = application.getStatus();
        if (!isValidStatusTransition(currentStatus, status)) {
            log.warn("[BS] 无效的状态流转，loanId={}, currentStatus={}, newStatus={}", 
                    loanId, currentStatus, status);
            return LoanResponse.error("无效的状态流转：" + currentStatus + " -> " + status);
        }
        
        application.setStatus(status);
        application.setUpdateBy(operatorId);
        application.setUpdateTime(new Date());
        
        if ("APPROVED".equals(status) || "REJECTED".equals(status)) {
            application.setReviewerId(operatorId);
            application.setReviewComment(comment);
            application.setReviewTime(new Date());
        }
        
        loanMapper.update(application);
        
        log.info("[BS] 贷款状态更新完成，loanId={}, oldStatus={}, newStatus={}", 
                loanId, currentStatus, status);
        
        return LoanResponse.success(loanId, status);
    }

    /**
     * 查询客户的贷款列表
     * 
     * @param customerId 客户编号
     * @return 贷款列表
     */
    public List<LoanResponse> listLoansByCustomer(String customerId) {
        List<LoanApplication> applications = loanMapper.selectByCustomerId(customerId);
        
        return applications.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * 审批贷款（风控审核）
     * 
     * @param loanId 贷款编号
     * @param approved 是否通过
     * @param reviewerId 审核人ID
     * @param comment 审核意见
     * @return 审批结果
     */
    @Transactional(rollbackFor = Exception.class)
    public LoanResponse approveLoan(String loanId, Boolean approved, String reviewerId, String comment) {
        LoanApplication application = loanMapper.selectById(loanId);
        
        if (application == null) {
            return LoanResponse.error("贷款记录不存在");
        }
        
        if (!"PENDING_REVIEW".equals(application.getStatus())) {
            return LoanResponse.error("该贷款不处于待审核状态");
        }
        
        String newStatus = approved ? "APPROVED" : "REJECTED";
        application.setStatus(newStatus);
        application.setReviewerId(reviewerId);
        application.setReviewComment(comment);
        application.setReviewTime(new Date());
        application.setUpdateTime(new Date());
        application.setUpdateBy(reviewerId);
        
        loanMapper.update(application);
        
        log.info("[BS] 贷款审批完成，loanId={}, approved={}, reviewerId={}", 
                loanId, approved, reviewerId);
        
        return LoanResponse.builder()
                .code("SUCCESS")
                .message(approved ? "审批通过" : "已拒绝")
                .loanId(loanId)
                .status(newStatus)
                .reviewComment(comment)
                .build();
    }

    // ========== 私有辅助方法 ==========

    /**
     * 计算利率
     * 包含优惠券逻辑和兜底机制
     */
    private BigDecimal calculateInterestRate(LoanRequest request, String riskLevel) {
        BigDecimal rate = BASE_INTEREST_RATE;
        
        // 根据风险等级调整利率（分支）
        if ("MEDIUM".equals(riskLevel)) {
            rate = rate.add(new BigDecimal("1.0")); // 中风险+1%
        }
        
        // 应用优惠券折扣（分支）
        if (Boolean.TRUE.equals(request.getUseCoupon()) && request.getCouponId() != null) {
            // 假设优惠券是2折券（20%折扣）
            rate = rate.multiply(new BigDecimal("0.2"));
            log.info("[BS] 应用优惠券折扣，couponId={}, discountRate=0.2", request.getCouponId());
        }
        
        // 利率兜底机制（关键分支）
        if (rate.compareTo(FLOOR_INTEREST_RATE) < 0) {
            log.info("[BS] 触发利率兜底，calculatedRate={}, floorRate={}", rate, FLOOR_INTEREST_RATE);
            rate = FLOOR_INTEREST_RATE;
        }
        
        return rate.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 计算月还款额
     */
    private BigDecimal calculateMonthlyPayment(BigDecimal amount, BigDecimal annualRate, 
                                                Integer term, String repaymentMethod) {
        // 简化计算，实际应根据还款方式使用不同公式
        BigDecimal monthlyRate = annualRate.divide(new BigDecimal("1200"), 10, RoundingMode.HALF_UP);
        
        if ("EQUAL_PRINCIPAL_INTEREST".equals(repaymentMethod)) {
            // 等额本息
            BigDecimal factor = monthlyRate.add(BigDecimal.ONE).pow(term);
            BigDecimal numerator = amount.multiply(monthlyRate).multiply(factor);
            BigDecimal denominator = factor.subtract(BigDecimal.ONE);
            return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        } else {
            // 其他还款方式简化计算
            return amount.divide(new BigDecimal(term), 2, RoundingMode.HALF_UP);
        }
    }

    /**
     * 构建拒绝响应
     */
    private LoanResponse buildRejectedResponse(String loanId, String reason) {
        return LoanResponse.builder()
                .code("BUSINESS_ERROR")
                .message(reason)
                .loanId(loanId)
                .status("REJECTED")
                .rejectReason(reason)
                .build();
    }

    /**
     * 构建贷款申请实体
     */
    private LoanApplication buildLoanApplication(LoanRequest request, String status, 
                                                  String riskLevel, Integer riskScore,
                                                  BigDecimal interestRate, BigDecimal monthlyPayment) {
        LoanApplication app = new LoanApplication();
        app.setLoanId(request.getLoanId());
        app.setCustomerId(request.getCustomerId());
        app.setAmount(request.getAmount());
        app.setLoanType(request.getLoanType());
        app.setTerm(request.getTerm());
        app.setRepaymentMethod(request.getRepaymentMethod());
        app.setStatus(status);
        app.setApplicantName(request.getApplicantName());
        app.setIdNo(request.getIdNo());
        app.setMobile(request.getMobile());
        app.setPurpose(request.getPurpose());
        app.setUseCoupon(request.getUseCoupon());
        app.setCouponId(request.getCouponId());
        app.setRiskLevel(riskLevel);
        app.setRiskScore(riskScore);
        app.setInterestRate(interestRate);
        app.setMonthlyPayment(monthlyPayment);
        app.setCreateTime(new Date());
        app.setUpdateTime(new Date());
        app.setVersion(0);
        app.setDeleted(false);
        
        // TODO: 转换JSON字段
        
        return app;
    }

    /**
     * 实体转换为响应DTO
     */
    private LoanResponse convertToResponse(LoanApplication app) {
        return LoanResponse.builder()
                .code("SUCCESS")
                .loanId(app.getLoanId())
                .status(app.getStatus())
                .reviewRequired("PENDING_REVIEW".equals(app.getStatus()))
                .approvedAmount(app.getAmount())
                .interestRate(app.getInterestRate())
                .monthlyPayment(app.getMonthlyPayment())
                .applyTime(app.getCreateTime())
                .reviewComment(app.getReviewComment())
                .build();
    }

    /**
     * 校验状态流转是否合法
     */
    private boolean isValidStatusTransition(String currentStatus, String newStatus) {
        switch (currentStatus) {
            case "PENDING":
                return "PENDING_REVIEW".equals(newStatus) || "AUTO_APPROVED".equals(newStatus) || "REJECTED".equals(newStatus);
            case "PENDING_REVIEW":
                return "APPROVED".equals(newStatus) || "REJECTED".equals(newStatus);
            case "AUTO_APPROVED":
            case "APPROVED":
                return "CANCELLED".equals(newStatus) || "DISBURSED".equals(newStatus) || "DISBURSE_FAILED".equals(newStatus);
            case "DISBURSE_FAILED":
                return "DISBURSED".equals(newStatus);
            case "DISBURSED":
                return "COMPLETED".equals(newStatus);
            default:
                return false;
        }
    }
}
