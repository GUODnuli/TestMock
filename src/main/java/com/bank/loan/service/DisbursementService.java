package com.bank.loan.service;

import com.bank.loan.dto.DisburseRequest;
import com.bank.loan.dto.DisburseResponse;
import com.bank.loan.entity.DisbursementRecord;
import com.bank.loan.entity.LoanApplication;
import com.bank.loan.external.CoreBankingService;
import com.bank.loan.mapper.DisbursementMapper;
import com.bank.loan.mapper.LoanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.UUID;

/**
 * 放款服务（BS层）
 * 交易代码：LN_LOAN_DISBURSE
 *
 * 流程：DB读 → 校验状态 → 校验重复放款 → 计算手续费 → 外呼核心银行 → DB写
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DisbursementService {

    private final LoanMapper loanMapper;
    private final DisbursementMapper disbursementMapper;
    private final CoreBankingService coreBankingService;

    /** 大额手续费费率（>100万） */
    private static final BigDecimal FEE_RATE_HIGH = new BigDecimal("0.005");
    /** 小额手续费费率（≤100万） */
    private static final BigDecimal FEE_RATE_LOW = new BigDecimal("0.002");
    /** 手续费阈值：100万 */
    private static final BigDecimal FEE_THRESHOLD = new BigDecimal("1000000");

    @Transactional(rollbackFor = Exception.class)
    public DisburseResponse disburse(DisburseRequest request) {
        String loanId = request.getLoanId();
        log.info("[BS] 开始处理放款请求，loanId={}", loanId);

        // 1. DB读：查询贷款记录
        LoanApplication loan = loanMapper.selectById(loanId);
        if (loan == null) {
            log.warn("[BS] 贷款记录不存在，loanId={}", loanId);
            return DisburseResponse.error("贷款记录不存在");
        }

        // 2. 校验状态：必须为 APPROVED 或 AUTO_APPROVED
        String status = loan.getStatus();
        if (!"APPROVED".equals(status) && !"AUTO_APPROVED".equals(status)) {
            log.warn("[BS] 贷款状态不允许放款，loanId={}, status={}", loanId, status);
            return DisburseResponse.businessError(loanId,
                    "当前状态[" + status + "]不允许放款，需为APPROVED或AUTO_APPROVED");
        }

        // 3. 校验重复放款：查 DISBURSEMENT_RECORD 是否有成功记录
        int successCount = disbursementMapper.countSuccessByLoanId(loanId);
        if (successCount > 0) {
            log.warn("[BS] 不可重复放款，loanId={}", loanId);
            return DisburseResponse.businessError(loanId, "该贷款已成功放款，不可重复放款");
        }

        // 4. 计算手续费
        BigDecimal amount = loan.getAmount();
        BigDecimal fee;
        if (amount.compareTo(FEE_THRESHOLD) > 0) {
            fee = amount.multiply(FEE_RATE_HIGH).setScale(2, RoundingMode.HALF_UP);
            log.info("[BS] 大额放款，费率0.5%，loanId={}, fee={}", loanId, fee);
        } else {
            fee = amount.multiply(FEE_RATE_LOW).setScale(2, RoundingMode.HALF_UP);
            log.info("[BS] 普通放款，费率0.2%，loanId={}, fee={}", loanId, fee);
        }

        // 5. 外呼核心银行系统划转资金
        log.info("[BS] 发起核心银行外呼，loanId={}, amount={}, targetAccount={}",
                loanId, amount, request.getTargetAccount());
        CoreBankingService.TransferResult transferResult =
                coreBankingService.transferFunds(loanId, amount, request.getTargetAccount());

        // 6. 根据外呼结果更新DB
        String recordId = "DISB" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Date now = new Date();

        DisbursementRecord record = new DisbursementRecord();
        record.setRecordId(recordId);
        record.setLoanId(loanId);
        record.setAmount(amount);
        record.setFee(fee);
        record.setTargetAccount(request.getTargetAccount());
        record.setTransferRef(transferResult.getTransferRef());
        record.setCreateTime(now);
        record.setUpdateTime(now);

        if (transferResult.isSuccess()) {
            // 外呼成功
            record.setStatus("SUCCESS");
            disbursementMapper.insert(record);

            loan.setStatus("DISBURSED");
            loan.setUpdateTime(now);
            loanMapper.update(loan);

            log.info("[BS] 放款成功，loanId={}, recordId={}, transferRef={}",
                    loanId, recordId, transferResult.getTransferRef());

            return DisburseResponse.builder()
                    .code("SUCCESS")
                    .message("放款成功")
                    .loanId(loanId)
                    .recordId(recordId)
                    .amount(amount)
                    .fee(fee)
                    .disburseStatus("DISBURSED")
                    .transferRef(transferResult.getTransferRef())
                    .disburseTime(now)
                    .build();
        } else {
            // 外呼失败
            record.setStatus("FAILED");
            record.setFailureReason(transferResult.getErrorMessage());
            disbursementMapper.insert(record);

            loan.setStatus("DISBURSE_FAILED");
            loan.setUpdateTime(now);
            loanMapper.update(loan);

            log.warn("[BS] 放款失败，loanId={}, reason={}", loanId, transferResult.getErrorMessage());

            return DisburseResponse.builder()
                    .code("BUSINESS_ERROR")
                    .message("放款失败：" + transferResult.getErrorMessage())
                    .loanId(loanId)
                    .recordId(recordId)
                    .amount(amount)
                    .fee(fee)
                    .disburseStatus("DISBURSE_FAILED")
                    .transferRef(transferResult.getTransferRef())
                    .failureReason(transferResult.getErrorMessage())
                    .disburseTime(now)
                    .build();
        }
    }
}
