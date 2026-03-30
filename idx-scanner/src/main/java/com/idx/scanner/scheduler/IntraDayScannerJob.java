package com.idx.scanner.scheduler;

import com.idx.scanner.service.StockScannerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class IntraDayScannerJob implements Job {
  private final StockScannerService stockScannerService;

  @Override
  public void execute(JobExecutionContext context) throws JobExecutionException {
    log.info("IntraDayScannerJob triggered");
    stockScannerService.scanOnce();
  }
}

