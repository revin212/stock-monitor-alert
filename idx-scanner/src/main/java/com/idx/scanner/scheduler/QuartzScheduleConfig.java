package com.idx.scanner.scheduler;

import com.idx.scanner.config.IdxScannerProperties;
import lombok.RequiredArgsConstructor;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.JobDetailFactoryBean;

import static org.quartz.JobBuilder.newJob;

@Configuration
@RequiredArgsConstructor
public class QuartzScheduleConfig {
  private final IdxScannerProperties props;

  @Bean
  public JobDetail intraDayScannerJobDetail() {
    return newJob(IntraDayScannerJob.class)
        .withIdentity("intraDayScannerJob")
        .storeDurably()
        .build();
  }

  @Bean
  public Trigger intraDayScannerTrigger(JobDetail intraDayScannerJobDetail) {
    int minutes = Math.max(1, props.getScan().getIntervalMinutes());
    return TriggerBuilder.newTrigger()
        .forJob(intraDayScannerJobDetail)
        .withIdentity("intraDayScannerTrigger")
        .withSchedule(SimpleScheduleBuilder.simpleSchedule()
            .withIntervalInMinutes(minutes)
            .repeatForever()
            .withMisfireHandlingInstructionNextWithExistingCount())
        .startNow()
        .build();
  }
}

