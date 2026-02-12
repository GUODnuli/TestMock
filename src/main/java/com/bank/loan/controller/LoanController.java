package com.bank.loan.controller;

import com.bank.loan.annotation.TransCode;
import com.bank.loan.dto.*;
import com.bank.loan.service.DisbursementService;
import com.bank.loan.service.LoanService;
import com.bank.loan.service.RepaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import java.util.List;

/**
 * 贷款控制器（UCC层）
 * 统一客户接触层，接收前端请求，调用业务服务层
 * 
 * @author Bank System
 * @version 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/loan")
@RequiredArgsConstructor
@Validated
public class LoanController {

    private final LoanService loanService;
    private final DisbursementService disbursementService;
    private final RepaymentService repaymentService;

    /**
     * 贷款申请
     * 交易代码：LN_LOAN_APPLY
     * 
     * @param request 贷款申请请求
     * @return 贷款申请响应
     */
    @PostMapping("/apply")
    @TransCode(value = "LN_LOAN_APPLY", name = "贷款申请", version = "v1", timeout = 60)
    public LoanResponse apply(@Valid @RequestBody LoanRequest request) {
        log.info("[LN_LOAN_APPLY] 收到贷款申请请求，loanId={}, customerId={}", 
                request.getLoanId(), request.getCustomerId());
        
        try {
            // 调用业务服务层处理申请
            LoanResponse response = loanService.submitApplication(request);
            
            log.info("[LN_LOAN_APPLY] 贷款申请处理完成，loanId={}, status={}", 
                    request.getLoanId(), response.getStatus());
            
            return response;
            
        } catch (IllegalArgumentException e) {
            log.warn("[LN_LOAN_APPLY] 参数校验失败：{}", e.getMessage());
            return LoanResponse.validationError(e.getMessage());
        } catch (Exception e) {
            log.error("[LN_LOAN_APPLY] 系统错误：{}", e.getMessage(), e);
            return LoanResponse.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 贷款查询
     * 交易代码：LN_LOAN_QUERY
     * 
     * @param loanId 贷款编号
     * @return 贷款详情
     */
    @GetMapping("/query/{loanId}")
    @TransCode(value = "LN_LOAN_QUERY", name = "贷款查询", version = "v1", timeout = 10)
    public LoanResponse query(
            @NotBlank(message = "贷款编号不能为空")
            @PathVariable String loanId) {
        
        log.info("[LN_LOAN_QUERY] 收到贷款查询请求，loanId={}", loanId);
        
        try {
            LoanResponse response = loanService.queryLoanDetail(loanId);
            
            log.info("[LN_LOAN_QUERY] 贷款查询完成，loanId={}", loanId);
            return response;
            
        } catch (Exception e) {
            log.error("[LN_LOAN_QUERY] 查询失败：{}", e.getMessage(), e);
            return LoanResponse.error("查询失败，请稍后重试");
        }
    }

    /**
     * 贷款状态更新
     * 交易代码：LN_LOAN_UPDATE
     * 
     * @param loanId 贷款编号
     * @param status 新状态
     * @param operatorId 操作员ID
     * @return 更新结果
     */
    @PostMapping("/update/{loanId}")
    @TransCode(value = "LN_LOAN_UPDATE", name = "贷款状态更新", version = "v1", timeout = 30)
    public LoanResponse updateStatus(
            @NotBlank(message = "贷款编号不能为空")
            @PathVariable String loanId,
            
            @NotBlank(message = "状态不能为空")
            @Pattern(regexp = "^(APPROVED|REJECTED|CANCELLED)$", message = "无效的状态值")
            @RequestParam String status,
            
            @NotBlank(message = "操作员ID不能为空")
            @RequestParam String operatorId,
            
            @RequestParam(required = false) String comment) {
        
        log.info("[LN_LOAN_UPDATE] 收到状态更新请求，loanId={}, status={}, operatorId={}", 
                loanId, status, operatorId);
        
        try {
            LoanResponse response = loanService.updateLoanStatus(loanId, status, operatorId, comment);
            
            log.info("[LN_LOAN_UPDATE] 状态更新完成，loanId={}, newStatus={}", loanId, status);
            return response;
            
        } catch (Exception e) {
            log.error("[LN_LOAN_UPDATE] 更新失败：{}", e.getMessage(), e);
            return LoanResponse.error("更新失败，请稍后重试");
        }
    }

    /**
     * 贷款列表查询（按客户）
     * 交易代码：LN_LOAN_LIST
     * 
     * @param customerId 客户编号
     * @return 贷款列表
     */
    @GetMapping("/list")
    @TransCode(value = "LN_LOAN_LIST", name = "贷款列表查询", version = "v1", timeout = 10)
    public List<LoanResponse> listByCustomer(
            @NotBlank(message = "客户编号不能为空")
            @RequestParam String customerId) {
        
        log.info("[LN_LOAN_LIST] 收到列表查询请求，customerId={}", customerId);
        
        return loanService.listLoansByCustomer(customerId);
    }

    /**
     * 贷款审批（风控审核）
     * 交易代码：LN_LOAN_APPROVE
     * 
     * @param loanId 贷款编号
     * @param approved 是否通过
     * @param reviewerId 审核人ID
     * @param comment 审核意见
     * @return 审批结果
     */
    @PostMapping("/approve/{loanId}")
    @TransCode(value = "LN_LOAN_APPROVE", name = "贷款审批", version = "v1", timeout = 30)
    public LoanResponse approve(
            @NotBlank @PathVariable String loanId,
            @RequestParam Boolean approved,
            @NotBlank @RequestParam String reviewerId,
            @RequestParam(required = false) String comment) {
        
        log.info("[LN_LOAN_APPROVE] 收到审批请求，loanId={}, approved={}, reviewerId={}", 
                loanId, approved, reviewerId);
        
        try {
            return loanService.approveLoan(loanId, approved, reviewerId, comment);
        } catch (Exception e) {
            log.error("[LN_LOAN_APPROVE] 审批失败：{}", e.getMessage(), e);
            return LoanResponse.error("审批失败，请稍后重试");
        }
    }

    /**
     * 贷款放款（含外呼核心银行）
     * 交易代码：LN_LOAN_DISBURSE
     *
     * @param request 放款请求
     * @return 放款结果
     */
    @PostMapping("/disburse")
    @TransCode(value = "LN_LOAN_DISBURSE", name = "贷款放款", version = "v1", timeout = 60)
    public DisburseResponse disburse(@Valid @RequestBody DisburseRequest request) {
        log.info("[LN_LOAN_DISBURSE] 收到放款请求，loanId={}, targetAccount={}",
                request.getLoanId(), request.getTargetAccount());

        try {
            DisburseResponse response = disbursementService.disburse(request);

            log.info("[LN_LOAN_DISBURSE] 放款处理完成，loanId={}, status={}",
                    request.getLoanId(), response.getDisburseStatus());
            return response;

        } catch (Exception e) {
            log.error("[LN_LOAN_DISBURSE] 放款异常：{}", e.getMessage(), e);
            return DisburseResponse.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 还款处理（DB状态驱动多分支）
     * 交易代码：LN_REPAY_PROCESS
     *
     * @param request 还款请求
     * @return 还款结果
     */
    @PostMapping("/repay")
    @TransCode(value = "LN_REPAY_PROCESS", name = "还款处理", version = "v1", timeout = 30)
    public RepayResponse repay(@Valid @RequestBody RepayRequest request) {
        log.info("[LN_REPAY_PROCESS] 收到还款请求，loanId={}, prepayment={}",
                request.getLoanId(), request.getPrepayment());

        try {
            RepayResponse response = repaymentService.repay(request);

            log.info("[LN_REPAY_PROCESS] 还款处理完成，loanId={}, repayType={}",
                    request.getLoanId(), response.getRepayType());
            return response;

        } catch (Exception e) {
            log.error("[LN_REPAY_PROCESS] 还款异常：{}", e.getMessage(), e);
            return RepayResponse.error("系统繁忙，请稍后重试");
        }
    }
}
