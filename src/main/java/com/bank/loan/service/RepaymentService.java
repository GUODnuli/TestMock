package com.bank.loan.service;

import com.bank.loan.dto.RepayRequest;
import com.bank.loan.dto.RepayResponse;
import com.bank.loan.entity.LoanApplication;
import com.bank.loan.entity.RepaymentSchedule;
import com.bank.loan.mapper.LoanMapper;
import com.bank.loan.mapper.RepaymentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;

/**
 * 还款服务（BS层）
 * 交易代码：LN_REPAY_PROCESS
 *
 * 根据DB中贷款状态和还款计划状态走不同分支：
 * 分支A：正常还款（dueDate >= 今天）
 * 分支B：逾期还款（dueDate < 今天，加罚息）
 * 分支C：提前还款（prepayment=true，可能有违约金）
 * 分支D：无需还款（全部PAID）
 * 分支E：状态不允许还款（非DISBURSED）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepaymentService {

    private final LoanMapper loanMapper;
    private final RepaymentMapper repaymentMapper;

    /** 逾期罚息率（日利率万分之五） */
    private static final BigDecimal OVERDUE_DAILY_RATE = new BigDecimal("0.0005");
    /** 提前还款违约金率（1%） */
    private static final BigDecimal PREPAY_PENALTY_RATE = new BigDecimal("0.01");
    /** 免违约金的剩余期数阈值 */
    private static final int PREPAY_FREE_THRESHOLD = 12;

    @Transactional(rollbackFor = Exception.class)
    public RepayResponse repay(RepayRequest request) {
        String loanId = request.getLoanId();
        boolean prepayment = Boolean.TRUE.equals(request.getPrepayment());
        log.info("[BS] 开始处理还款请求，loanId={}, prepayment={}", loanId, prepayment);

        // 1. DB读：查询贷款记录
        LoanApplication loan = loanMapper.selectById(loanId);

        // 分支E：贷款不存在
        if (loan == null) {
            log.warn("[BS] 贷款记录不存在，loanId={}", loanId);
            return RepayResponse.error("贷款记录不存在");
        }

        // 分支E：状态不是DISBURSED
        if (!"DISBURSED".equals(loan.getStatus())) {
            log.warn("[BS] 贷款状态不允许还款，loanId={}, status={}", loanId, loan.getStatus());
            return RepayResponse.businessError(loanId,
                    "当前状态[" + loan.getStatus() + "]不允许还款，需为DISBURSED");
        }

        // 2. DB读：查询当期PENDING的还款计划
        RepaymentSchedule currentPeriod = repaymentMapper.selectCurrentPendingPeriod(loanId);

        // 分支D：无PENDING的还款计划（全部已还完）
        if (currentPeriod == null) {
            log.info("[BS] 无待还款计划，loanId={}", loanId);
            return RepayResponse.businessError(loanId, "所有期数已还清，无需重复还款");
        }

        int pendingCount = repaymentMapper.countPendingByLoanId(loanId);
        Date now = new Date();

        // 分支C：提前还款
        if (prepayment) {
            return handlePrepayment(loan, currentPeriod, pendingCount, now);
        }

        // 判断是否逾期
        Date dueDate = currentPeriod.getDueDate();
        boolean isOverdue = dueDate.before(now);

        if (isOverdue) {
            // 分支B：逾期还款
            return handleOverdueRepayment(loan, currentPeriod, pendingCount, now);
        } else {
            // 分支A：正常还款
            return handleNormalRepayment(loan, currentPeriod, pendingCount, now);
        }
    }

    /**
     * 分支A：正常还款
     */
    private RepayResponse handleNormalRepayment(LoanApplication loan, RepaymentSchedule current,
                                                 int pendingCount, Date now) {
        String loanId = loan.getLoanId();
        log.info("[BS] 正常还款，loanId={}, period={}", loanId, current.getPeriod());

        // 更新当期还款计划
        current.setStatus("PAID");
        current.setPayTime(now);
        current.setPenalty(BigDecimal.ZERO);
        current.setUpdateTime(now);
        repaymentMapper.update(current);

        int remainingPeriods = pendingCount - 1;

        // 子分支：还完最后一期 → 贷款状态改为COMPLETED
        if (remainingPeriods == 0) {
            loan.setStatus("COMPLETED");
            loan.setUpdateTime(now);
            loanMapper.update(loan);
            log.info("[BS] 最后一期还清，贷款状态变更为COMPLETED，loanId={}", loanId);
        }

        return RepayResponse.builder()
                .code("SUCCESS")
                .message(remainingPeriods == 0 ? "最后一期还款成功，贷款已结清" : "正常还款成功")
                .loanId(loanId)
                .repayType("NORMAL")
                .period(current.getPeriod())
                .principal(current.getPrincipal())
                .interest(current.getInterest())
                .penalty(BigDecimal.ZERO)
                .totalRepaid(current.getTotalAmount())
                .loanStatus(remainingPeriods == 0 ? "COMPLETED" : "DISBURSED")
                .remainingPeriods(remainingPeriods)
                .repayTime(now)
                .build();
    }

    /**
     * 分支B：逾期还款（加罚息）
     */
    private RepayResponse handleOverdueRepayment(LoanApplication loan, RepaymentSchedule current,
                                                   int pendingCount, Date now) {
        String loanId = loan.getLoanId();
        log.info("[BS] 逾期还款，loanId={}, period={}", loanId, current.getPeriod());

        // 计算逾期天数和罚息
        long overdueDays = (now.getTime() - current.getDueDate().getTime()) / (1000 * 60 * 60 * 24);
        BigDecimal penalty = current.getTotalAmount()
                .multiply(OVERDUE_DAILY_RATE)
                .multiply(new BigDecimal(overdueDays))
                .setScale(2, RoundingMode.HALF_UP);
        log.info("[BS] 逾期{}天，罚息={}，loanId={}", overdueDays, penalty, loanId);

        BigDecimal totalRepaid = current.getTotalAmount().add(penalty);

        // 更新当期还款计划
        current.setStatus("PAID");
        current.setPayTime(now);
        current.setPenalty(penalty);
        current.setUpdateTime(now);
        repaymentMapper.update(current);

        int remainingPeriods = pendingCount - 1;

        if (remainingPeriods == 0) {
            loan.setStatus("COMPLETED");
            loan.setUpdateTime(now);
            loanMapper.update(loan);
        }

        return RepayResponse.builder()
                .code("SUCCESS")
                .message("逾期还款成功，逾期" + overdueDays + "天，罚息" + penalty + "元")
                .loanId(loanId)
                .repayType("OVERDUE")
                .period(current.getPeriod())
                .principal(current.getPrincipal())
                .interest(current.getInterest())
                .penalty(penalty)
                .totalRepaid(totalRepaid)
                .loanStatus(remainingPeriods == 0 ? "COMPLETED" : "DISBURSED")
                .remainingPeriods(remainingPeriods)
                .repayTime(now)
                .build();
    }

    /**
     * 分支C：提前还款
     * 子分支：剩余期数 > 12 → 收1%违约金；≤ 12 → 免违约金
     */
    private RepayResponse handlePrepayment(LoanApplication loan, RepaymentSchedule current,
                                            int pendingCount, Date now) {
        String loanId = loan.getLoanId();
        log.info("[BS] 提前还款，loanId={}, 剩余期数={}", loanId, pendingCount);

        // 计算剩余本金总额（简化：用remaining * current.principal估算）
        BigDecimal remainingPrincipal = current.getPrincipal().multiply(new BigDecimal(pendingCount));

        // 子分支：违约金计算
        BigDecimal penalty;
        if (pendingCount > PREPAY_FREE_THRESHOLD) {
            penalty = remainingPrincipal.multiply(PREPAY_PENALTY_RATE).setScale(2, RoundingMode.HALF_UP);
            log.info("[BS] 剩余期数{}(>12)，收取1%违约金={}，loanId={}", pendingCount, penalty, loanId);
        } else {
            penalty = BigDecimal.ZERO;
            log.info("[BS] 剩余期数{}(<=12)，免违约金，loanId={}", pendingCount, loanId);
        }

        BigDecimal totalRepaid = remainingPrincipal.add(penalty);

        // 批量标记所有PENDING为PAID
        repaymentMapper.markAllPendingAsPaid(loanId);

        // 贷款状态改为COMPLETED
        loan.setStatus("COMPLETED");
        loan.setUpdateTime(now);
        loanMapper.update(loan);

        log.info("[BS] 提前还款完成，loanId={}, totalRepaid={}", loanId, totalRepaid);

        return RepayResponse.builder()
                .code("SUCCESS")
                .message(pendingCount > PREPAY_FREE_THRESHOLD
                        ? "提前还款成功，收取违约金" + penalty + "元"
                        : "提前还款成功，免违约金")
                .loanId(loanId)
                .repayType("PREPAYMENT")
                .period(current.getPeriod())
                .principal(remainingPrincipal)
                .interest(BigDecimal.ZERO)
                .penalty(penalty)
                .totalRepaid(totalRepaid)
                .loanStatus("COMPLETED")
                .remainingPeriods(0)
                .repayTime(now)
                .build();
    }
}
