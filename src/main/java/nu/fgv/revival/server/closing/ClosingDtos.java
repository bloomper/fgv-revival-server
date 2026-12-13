/*
 * Copyright 2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nu.fgv.revival.server.closing;

import nu.fgv.revival.server.decisionlog.LogEntrySummaryDto;
import nu.fgv.revival.server.staffing.StaffingDtos.ParticipantRef;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * GraphQL's closing types (closing.graphqls).
 *
 * @author Anders Jacobsson
 * @since 1.0
 */
public final class ClosingDtos {

    private ClosingDtos() {
    }

    public record SyncPreviewDto(UUID revivalId, String hash, boolean spexregisterRevivalExists,
                                 List<SyncParticipantPreviewDto> participants,
                                 List<ParticipantRef> excluded, @Nullable Integer membershipYear,
                                 @Nullable SyncPerformancesPreviewDto performances,
                                 @Nullable SyncPaymentPreviewDto payment, @Nullable SyncRunDto lastRun) {
    }

    /**
     * What the revival's page in Spexipedia gets from its shows, and whether an earlier run wrote it already.
     */
    public record SyncPerformancesPreviewDto(@Nullable LocalDate premiere, List<String> venues, int performances, boolean exists) {
    }

    /**
     * The payment request for the memberships the revival pays: for how many, and whether it was made already.
     */
    public record SyncPaymentPreviewDto(int year, int participants, boolean exists) {
    }

    /**
     * What Medlemskap says of the request for the revival's memberships: what to pay, to whom, with what message, and how
     * much has been paid.
     */
    public record MembershipPaymentDto(String reference, int amount, int paid, String status, int included,
                                       @Nullable String swishNumber, @Nullable String bankgiro,
                                       @Nullable String bankAccount,
                                       @Nullable String payeeName) {
    }

    public record SyncParticipantPreviewDto(ParticipantRef participant, List<SyncOperationPreviewDto> operations) {
    }

    public record SyncOperationPreviewDto(SyncOperation operation, @Nullable String detail, boolean exists) {
    }

    /**
     * A run; {@code done} counts steps written or found, {@code startedBy} is a person id the GraphQL layer resolves.
     */
    public record SyncRunDto(UUID id, UUID revivalId, SyncRunStatus status, @Nullable UUID startedById,
                             Instant startedAt, @Nullable Instant finishedAt,
                             int total, int done, int failed) {

        static SyncRunDto of(final SyncRun run, final List<SyncStep> steps) {
            return new SyncRunDto(run.getUuid(), run.getRevivalUuid(), run.getStatus(), run.getStartedByUuid(), run.getStartedAt(), run.getFinishedAt(),
                    steps.size(), (int) steps.stream().filter(step -> step.getStatus().isComplete()).count(),
                    (int) steps.stream().filter(step -> step.getStatus() == SyncStepStatus.FAILED).count());
        }
    }

    public record SyncFailureDto(@Nullable ParticipantRef participant, SyncOperation operation, String reason) {
    }

    public record ClosingStatusDto(@Nullable BigDecimal actualResult, @Nullable BigDecimal loanAmount,
                                   boolean loanRepaid,
                                   @Nullable LogEntrySummaryDto surplusDecision, @Nullable Integer membershipYear,
                                   int membershipsPaid, @Nullable MembershipPaymentDto membershipPayment,
                                   int suggestions,
                                   @Nullable SyncRunDto lastSync, @Nullable Instant anonymizedAt,
                                   @Nullable LocalDate autoAnonymizeOn) {
    }
}
