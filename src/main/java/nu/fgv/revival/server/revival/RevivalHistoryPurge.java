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

package nu.fgv.revival.server.revival;

import lombok.extern.slf4j.Slf4j;
import nu.fgv.revival.server.member.AccessPolicy;
import nu.fgv.revival.server.person.CallerService;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Removes the history of a deleted revival for good, with that of everything that belonged to it, and the revisions left
 * empty. Deleting a revival otherwise keeps its history, and in it names written as free text: who owned a log row, who
 * paid, who else was at a meeting.
 * <p>
 * Runs in a transaction of its own after the deletion, since Envers writes the deletion's own revision, with a last copy
 * of every row, when that transaction commits.
 *
 * @author Anders Jacobsson
 * @since 1.0
 */
@Component
@Slf4j
public class RevivalHistoryPurge {

    private static final int BATCH = 500;

    /**
     * The history that names the row it belongs to rather than the revival.
     */
    private static final List<Child> CHILDREN = List.of(
            new Child("log_entry_tag_audit", "entry_id", "log_entry_audit"),
            new Child("material_position_audit", "material_id", "material_audit"),
            new Child("meeting_agenda_point_audit", "meeting_id", "meeting_audit"),
            new Child("meeting_attendee_audit", "meeting_id", "meeting_audit"),
            new Child("revival_member_capability_audit", "member_id", "revival_member_audit"),
            new Child("sync_step_audit", "run_id", "sync_run_audit"),
            new Child("mailing_recipient_audit", "mailing_id", "mailing_audit"),
            new Child("shift_assignment_audit", "slot_id", "shift_slot_audit"),
            new Child("availability_audit", "event_id", "event_audit"));

    private final JdbcClient jdbcClient;
    private final CallerService callerService;
    private final AccessPolicy accessPolicy;

    public RevivalHistoryPurge(final JdbcClient jdbcClient, final CallerService callerService, final AccessPolicy accessPolicy) {
        this.jdbcClient = jdbcClient;
        this.callerService = callerService;
        this.accessPolicy = accessPolicy;
    }

    /**
     * SUPER_ADMIN. Only for a revival that is deleted: the history of one that exists is needed to show and restore it.
     *
     * @param uuid the external id of the deleted revival
     */
    @Transactional
    public void purge(final UUID uuid) {
        accessPolicy.requireDeleteRevival(callerService.current());
        if (jdbcClient.sql("SELECT COUNT(*) FROM revival WHERE uuid = :uuid").param("uuid", uuid.toString()).query(Long.class).single() > 0) {
            throw new IllegalStateException("The revival is not deleted");
        }
        jdbcClient.sql("SELECT DISTINCT id FROM revival_audit WHERE uuid = :uuid").param("uuid", uuid.toString()).query(Long.class).list()
                .forEach(this::purge);
    }

    private void purge(final Long revivalId) {
        final Set<Long> revisions = new HashSet<>();

        // Children before the tables that tell which revival they belong to
        CHILDREN.forEach(child -> remove(child.table(),
                "%s IN (SELECT x.id FROM (SELECT DISTINCT id FROM %s WHERE revival_id = :revivalId) x)".formatted(child.column(), child.parent()),
                revivalId, revisions));
        tables("revival_id").forEach(table -> remove(table, "revival_id = :revivalId", revivalId, revisions));
        remove("revival_audit", "id = :revivalId", revivalId, revisions);

        log.info("Purged the history of revival {}, {} revisions left empty were removed", revivalId, removeEmpty(revisions));
    }

    /**
     * Every history table with the column, read from the database so that a table added later is not forgotten.
     */
    private List<String> tables(final String column) {
        return jdbcClient.sql("""
                        SELECT c.table_name FROM information_schema.columns c
                        WHERE c.table_schema = DATABASE() AND c.column_name = :column AND RIGHT(c.table_name, 6) = '_audit'
                        ORDER BY c.table_name""")
                .param("column", column).query(String.class).list();
    }

    private void remove(final String table, final String condition, final Long revivalId, final Set<Long> revisions) {
        jdbcClient.sql("SELECT rev, revend FROM %s WHERE %s".formatted(table, condition)).param("revivalId", revivalId)
                .query((rs, _) -> {
                    revisions.add(rs.getLong("rev"));

                    final long end = rs.getLong("revend");

                    if (!rs.wasNull()) {
                        revisions.add(end);
                    }
                    return end;
                }).list();
        jdbcClient.sql("DELETE FROM %s WHERE %s".formatted(table, condition)).param("revivalId", revivalId).update();
    }

    /**
     * A revision that also changed something else stays, with who made it and why.
     */
    private int removeEmpty(final Collection<Long> revisions) {
        final Set<Long> empty = new HashSet<>(revisions);
        final List<String> tables = tables("rev");

        for (final List<Long> batch : batches(revisions)) {
            for (final String table : tables) {
                for (final String column : List.of("rev", "revend")) {
                    empty.removeAll(jdbcClient.sql("SELECT DISTINCT %s FROM %s WHERE %s IN (:revisions)".formatted(column, table, column))
                            .param("revisions", batch).query(Long.class).set());
                }
            }
        }
        for (final List<Long> batch : batches(empty)) {
            jdbcClient.sql("DELETE FROM revchanges WHERE rev IN (:revisions)").param("revisions", batch).update();
            jdbcClient.sql("DELETE FROM revinfo WHERE id IN (:revisions)").param("revisions", batch).update();
        }
        return empty.size();
    }

    private static List<List<Long>> batches(final Collection<Long> values) {
        final List<Long> all = List.copyOf(values);
        final List<List<Long>> batches = new ArrayList<>();

        for (int i = 0; i < all.size(); i += BATCH) {
            batches.add(all.subList(i, Math.min(all.size(), i + BATCH)));
        }
        return batches;
    }

    private record Child(String table, String column, String parent) {
    }
}
