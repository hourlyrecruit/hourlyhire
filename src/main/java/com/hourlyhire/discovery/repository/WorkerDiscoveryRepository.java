
package com.hourlyhire.discovery.repository;

import com.hourlyhire.workforce.entity.WorkerProfile;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;

@Repository
public interface WorkerDiscoveryRepository
        extends JpaRepository<WorkerProfile, Long> {

    @Query(
            value = """
            SELECT wp.*
            FROM public.worker_profiles wp
            WHERE wp.is_discoverable = true
              AND wp.profile_status = 'ACTIVE'
              AND wp.verification_status = 'VERIFIED'

              -- Multiple skill filtering (ANY / OR)
              AND (
                  CAST(:skillIds AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.worker_skills ws
                      JOIN public.skills s
                        ON s.id = ws.skill_id
                      WHERE ws.worker_profile_id = wp.id
                        AND ws.skill_id = ANY(
                            string_to_array(
                                CAST(:skillIds AS TEXT), ','
                            )::BIGINT[]
                        )
                        AND s.active = true
                  )
              )

              -- Service area filtering
              AND (
                  CAST(:serviceAreaId AS BIGINT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.id = :serviceAreaId
                        AND sa.active = true
                  )
              )

              -- City filtering
              AND (
                  CAST(:city AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND LOWER(TRIM(sa.city)) =
                            LOWER(TRIM(CAST(:city AS TEXT)))
                  )
              )

              -- State filtering
              AND (
                  CAST(:state AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND LOWER(TRIM(sa.state)) =
                            LOWER(TRIM(CAST(:state AS TEXT)))
                  )
              )

              -- Pincode filtering
              AND (
                  CAST(:pincode AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND TRIM(sa.pincode) =
                            TRIM(CAST(:pincode AS TEXT))
                  )
              )

              -- Availability filtering
              AND (
                  CAST(:availableFromDate AS DATE) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.worker_availabilities wa
                      WHERE wa.worker_profile_id = wp.id
                        AND wa.available = true
                        AND (
                            (
                                wa.availability_type = 'DATE_SPECIFIC'
                                AND wa.available_date = :availableFromDate
                                AND wa.start_time <= :availableFromTime
                                AND wa.end_time >= :availableToTime
                            )
                            OR
                            (
                                wa.availability_type = 'WEEKLY'
                                AND wa.day_of_week = :availableFromDay
                                AND wa.start_time <= :availableFromTime
                                AND wa.end_time >= :availableToTime
                            )
                        )
                  )
              )

            ORDER BY
                CASE
                    WHEN :sortField = 'createdAt'
                     AND :sortDirection = 'asc'
                    THEN wp.created_at
                END ASC,

                CASE
                    WHEN :sortField = 'createdAt'
                     AND :sortDirection = 'desc'
                    THEN wp.created_at
                END DESC,

                CASE
                    WHEN :sortField = 'workerId'
                     AND :sortDirection = 'asc'
                    THEN wp.id
                END ASC,

                CASE
                    WHEN :sortField = 'workerId'
                     AND :sortDirection = 'desc'
                    THEN wp.id
                END DESC,

                wp.id DESC
            """,

            countQuery = """
            SELECT COUNT(*)
            FROM public.worker_profiles wp
            WHERE wp.is_discoverable = true
              AND wp.profile_status = 'ACTIVE'
              AND wp.verification_status = 'VERIFIED'

              -- Multiple skill filtering (ANY / OR)
              AND (
                  CAST(:skillIds AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.worker_skills ws
                      JOIN public.skills s
                        ON s.id = ws.skill_id
                      WHERE ws.worker_profile_id = wp.id
                        AND ws.skill_id = ANY(
                            string_to_array(
                                CAST(:skillIds AS TEXT), ','
                            )::BIGINT[]
                        )
                        AND s.active = true
                  )
              )

              -- Service area filtering
              AND (
                  CAST(:serviceAreaId AS BIGINT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.id = :serviceAreaId
                        AND sa.active = true
                  )
              )

              -- City filtering
              AND (
                  CAST(:city AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND LOWER(TRIM(sa.city)) =
                            LOWER(TRIM(CAST(:city AS TEXT)))
                  )
              )

              -- State filtering
              AND (
                  CAST(:state AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND LOWER(TRIM(sa.state)) =
                            LOWER(TRIM(CAST(:state AS TEXT)))
                  )
              )

              -- Pincode filtering
              AND (
                  CAST(:pincode AS TEXT) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.service_areas sa
                      WHERE sa.worker_profile_id = wp.id
                        AND sa.active = true
                        AND TRIM(sa.pincode) =
                            TRIM(CAST(:pincode AS TEXT))
                  )
              )

              -- Availability filtering
              AND (
                  CAST(:availableFromDate AS DATE) IS NULL
                  OR EXISTS (
                      SELECT 1
                      FROM public.worker_availabilities wa
                      WHERE wa.worker_profile_id = wp.id
                        AND wa.available = true
                        AND (
                            (
                                wa.availability_type = 'DATE_SPECIFIC'
                                AND wa.available_date = :availableFromDate
                                AND wa.start_time <= :availableFromTime
                                AND wa.end_time >= :availableToTime
                            )
                            OR
                            (
                                wa.availability_type = 'WEEKLY'
                                AND wa.day_of_week = :availableFromDay
                                AND wa.start_time <= :availableFromTime
                                AND wa.end_time >= :availableToTime
                            )
                        )
                  )
              )
            """,

            nativeQuery = true
    )
    Page<WorkerProfile> searchWorkers(
            @Param("skillIds") String skillIds,
            @Param("serviceAreaId") Long serviceAreaId,
            @Param("city") String city,
            @Param("state") String state,
            @Param("pincode") String pincode,
            @Param("availableFromDate") LocalDate availableFromDate,
            @Param("availableFromTime") LocalTime availableFromTime,
            @Param("availableToTime") LocalTime availableToTime,
            @Param("availableFromDay") String availableFromDay,
            @Param("sortField") String sortField,
            @Param("sortDirection") String sortDirection,
            Pageable pageable
    );
}
