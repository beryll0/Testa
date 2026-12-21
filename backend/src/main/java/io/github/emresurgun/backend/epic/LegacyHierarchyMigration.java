package io.github.emresurgun.backend.epic;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-time data migration from the old Sprint -> Epic -> Requirement hierarchy to Epic -> Requirement -> Sprint.
 *
 * Hibernate's schema update adds the new columns but never drops the old, required {@code epics.sprint_id}, which
 * would make every new epic insert fail. On startup this copies each epic's old sprint into the new columns
 * (project, start and end dates, and the sprint of its requirements) and then drops the old column. When the old
 * column does not exist, as on a fresh database, it does nothing.
 */
@Component
public class LegacyHierarchyMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyHierarchyMigration.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Number legacyColumns = (Number) entityManager.createNativeQuery(
                "select count(*) from information_schema.columns "
                        + "where table_schema = current_schema() and table_name = 'epics' and column_name = 'sprint_id'"
        ).getSingleResult();
        if (legacyColumns.longValue() == 0) {
            return;
        }

        int epics = entityManager.createNativeQuery(
                "update epics e set project_id = coalesce(e.project_id, s.project_id), "
                        + "start_date = coalesce(e.start_date, s.start_date), "
                        + "end_date = coalesce(e.end_date, s.end_date) "
                        + "from sprints s where e.sprint_id = s.id"
        ).executeUpdate();
        int requirements = entityManager.createNativeQuery(
                "update requirements r set sprint_id = e.sprint_id "
                        + "from epics e where r.epic_id = e.id and r.sprint_id is null"
        ).executeUpdate();
        entityManager.createNativeQuery("alter table epics drop column sprint_id").executeUpdate();
        log.info("Migrated {} epics and {} requirements to the Epic -> Requirement -> Sprint hierarchy", epics, requirements);
    }
}
