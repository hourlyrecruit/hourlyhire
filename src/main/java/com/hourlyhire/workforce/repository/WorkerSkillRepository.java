
package com.hourlyhire.workforce.repository;

import com.hourlyhire.workforce.entity.WorkerSkill;
import com.hourlyhire.workforce.enums.ProficiencyLevel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkerSkillRepository
        extends JpaRepository<WorkerSkill, Long> {

    @Query("""
    SELECT ws
    FROM WorkerSkill ws
    JOIN FETCH ws.skill s
    WHERE ws.workerProfile.id = :workerProfileId
      AND s.active = true
    ORDER BY s.name ASC
    """)
    List<WorkerSkill> findActiveSkillsByWorkerProfileId(
            @Param("workerProfileId") Long workerProfileId
    );
    @Query("""
    SELECT ws
    FROM WorkerSkill ws
    JOIN FETCH ws.skill s
    WHERE ws.workerProfile.id IN :workerProfileIds
      AND s.active = true
    ORDER BY ws.workerProfile.id ASC, s.name ASC
    """)
    List<WorkerSkill> findActiveSkillsByWorkerProfileIds(
            @Param("workerProfileIds") List<Long> workerProfileIds
    );


    List<WorkerSkill> findByWorkerProfile_Id(Long workerProfileId);

    List<WorkerSkill> findBySkill_Id(Long skillId);

    Optional<WorkerSkill> findByWorkerProfile_IdAndSkill_Id(
            Long workerProfileId,
            Long skillId
    );

    boolean existsByWorkerProfile_IdAndSkill_Id(
            Long workerProfileId,
            Long skillId
    );

    void deleteByWorkerProfile_IdAndSkill_Id(
            Long workerProfileId,
            Long skillId
    );

    List<WorkerSkill> findByProficiencyLevel(
            ProficiencyLevel proficiencyLevel
    );
}
