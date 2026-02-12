package com.bank.loan.external;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * 核心银行外呼服务
 * 模拟调用核心银行系统进行资金划转
 */
@Slf4j
@Service
public class CoreBankingService {

    /** 外呼失败的金额阈值：> 500万则失败 */
    private static final BigDecimal TRANSFER_FAIL_THRESHOLD = new BigDecimal("5000000");

    /**
     * 划转资金
     * 模拟核心银行系统的资金划转接口（CB_FUND_TRANSFER）
     *
     * @param loanId        贷款编号
     * @param amount        划转金额
     * @param targetAccount 目标账户
     * @return 划转结果
     */
    public TransferResult transferFunds(String loanId, BigDecimal amount, String targetAccount) {
        log.info("[External] 调用核心银行划转资金，loanId={}, amount={}, targetAccount={}",
                loanId, amount, targetAccount);

        // 模拟外部服务调用延迟
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        String transferRef = "TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        // 判定逻辑：金额 > 500万 → 失败，≤ 500万 → 成功
        if (amount.compareTo(TRANSFER_FAIL_THRESHOLD) > 0) {
            log.warn("[External] 核心银行划转失败，loanId={}, amount={}, reason=金额超限",
                    loanId, amount);
            TransferResult result = new TransferResult();
            result.setSuccess(false);
            result.setTransferRef(transferRef);
            result.setErrorCode("CB_AMOUNT_EXCEED");
            result.setErrorMessage("划转金额超过单笔限额，请联系柜面处理");
            return result;
        }

        log.info("[External] 核心银行划转成功，loanId={}, transferRef={}", loanId, transferRef);
        TransferResult result = new TransferResult();
        result.setSuccess(true);
        result.setTransferRef(transferRef);
        return result;
    }

    /**
     * 划转结果
     */
    @Data
    public static class TransferResult {
        /** 是否成功 */
        private boolean success;
        /** 划转流水号 */
        private String transferRef;
        /** 错误码（失败时） */
        private String errorCode;
        /** 错误信息（失败时） */
        private String errorMessage;
    }
}
