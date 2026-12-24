package com.yngs.lab.task;

import com.yngs.lab.service.BorrowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 逾期扫描定时任务：每小时把借出中且超应还时间的记录置为 OVERDUE。
 * 另在借用列表查询时也会同步刷新一次（见 BorrowServiceImpl.myPage/page），
 * VO 层还有动态逾期标记，三重保障状态及时。
 */
@Component
public class OverdueScanTask {

    private static final Logger log = LoggerFactory.getLogger(OverdueScanTask.class);

    private final BorrowService borrowService;

    public OverdueScanTask(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @Scheduled(cron = "0 0 * * * ?")
    public void scanOverdue() {
        int updated = borrowService.markOverdue();
        if (updated > 0) {
            log.info("逾期扫描：{} 条借用记录置为逾期", updated);
        }
    }
}
