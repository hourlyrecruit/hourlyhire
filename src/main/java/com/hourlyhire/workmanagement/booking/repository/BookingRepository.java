
package com.hourlyhire.workmanagement.booking.repository;

import com.hourlyhire.workmanagement.booking.entity.Booking;
import com.hourlyhire.workmanagement.booking.enums.BookingStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findAllByEmployerProfile_Id(Long employerProfileId);

    List<Booking> findAllByWorkerProfile_Id(Long workerProfileId);

    Optional<Booking> findByIdAndEmployerProfile_Id(
            Long bookingId,
            Long employerProfileId
    );

    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
        FROM Booking b
        WHERE b.workerProfile.id = :workerProfileId
          AND b.workDate = :workDate
          AND b.status IN :blockingStatuses
          AND b.startTime < :requestedEndTime
          AND b.endTime > :requestedStartTime
          AND (:excludedBookingId IS NULL OR b.id <> :excludedBookingId)
        """)
    boolean existsOverlappingBooking(
            @Param("workerProfileId") Long workerProfileId,
            @Param("workDate") LocalDate workDate,
            @Param("requestedStartTime") LocalTime requestedStartTime,
            @Param("requestedEndTime") LocalTime requestedEndTime,
            @Param("blockingStatuses") List<BookingStatus> blockingStatuses,
            @Param("excludedBookingId") Long excludedBookingId
    );
}
