package dev.jotadev.leadback.followup;

import dev.jotadev.leadback.followup.dto.DispatchReport;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Dispara o worker periodicamente. Desligado nos testes, que chamam o dispatcher direto com horário controlado. */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "leadback.followups.dispatcher.enabled", havingValue = "true", matchIfMissing = true)
public class FollowupDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(FollowupDispatchJob.class);

    private final FollowupDispatcher dispatcher;
    private final Clock clock;

    public FollowupDispatchJob(FollowupDispatcher dispatcher, Clock clock) {
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${leadback.followups.dispatcher.interval:PT1M}",
            initialDelayString = "${leadback.followups.dispatcher.initial-delay:PT30S}")
    public void run() {
        DispatchReport report = dispatcher.dispatchDue(Instant.now(clock), null);
        if (report.sent() + report.cancelledByReply() > 0) {
            log.info("Worker de follow-up: enviados={} cancelados_por_resposta={} adiados={}", report.sent(),
                    report.cancelledByReply(), report.skipped());
        }
    }
}
