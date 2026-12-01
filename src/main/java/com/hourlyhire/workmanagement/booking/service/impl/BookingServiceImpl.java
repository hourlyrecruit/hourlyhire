
package com.hourlyhire.workmanagement.booking.service.impl;

import com.hourlyhire.authentication.enums.Role;
import com.hourlyhire.security.jwt.AuthenticatedUser;
import com.hourlyhire.shared.exception.ResourceNotFoundException;

import com.hourlyhire.workforce.entity.EmployerProfile;
import com.hourlyhire.workforce.entity.WorkerProfile;
import com.hourlyhire.workforce.entity.WorkerAvailability;
import com.hourlyhire.workforce.enums.AvailabilityType;
import com.hourlyhire.workforce.enums.ProfileStatus;
import com.hourlyhire.workforce.enums.VerificationStatus;
import com.hourlyhire.workforce.repository.EmployerProfileRepository;
import com.hourlyhire.workforce.repository.WorkerProfileRepository;
import com.hourlyhire.workforce.repository.WorkerAvailabilityRepository;

import com.hourlyhire.workmanagement.booking.dto.request.BookingRequest;
import com.hourlyhire.workmanagement.booking.dto.response.BookingResponse;
import com.hourlyhire.workmanagement.booking.entity.Booking;
import com.hourlyhire.workmanagement.booking.enums.BookingStatus;
import com.hourlyhire.workmanagement.booking.mapper.BookingMapper;
import com.hourlyhire.workmanagement.booking.repository.BookingRepository;
import com.hourlyhire.workmanagement.booking.service.BookingService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final EmployerProfileRepository employerProfileRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final WorkerAvailabilityRepository workerAvailabilityRepository;
    private final BookingMapper bookingMapper;

    private static final List<BookingStatus> BLOCKING_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.ACCEPTED,
            BookingStatus.IN_PROGRESS
    );

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            EmployerProfileRepository employerProfileRepository,
            WorkerProfileRepository workerProfileRepository,
            WorkerAvailabilityRepository workerAvailabilityRepository,
            BookingMapper bookingMapper) {

        this.bookingRepository = bookingRepository;
        this.employerProfileRepository = employerProfileRepository;
        this.workerProfileRepository = workerProfileRepository;
        this.workerAvailabilityRepository = workerAvailabilityRepository;
        this.bookingMapper = bookingMapper;
    }

    // =====================================================
    // AUTHENTICATION HELPERS
    // =====================================================

    private WorkerProfile getAuthenticatedWorker() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AccessDeniedException("User is not authenticated");
        }

        if (user.role() != Role.WORKER) {
            throw new AccessDeniedException(
                    "Only workers can accept or reject bookings"
            );
        }

        return workerProfileRepository.findByUserAccount_Id(user.id())
                .orElseThrow(() ->
                        new IllegalArgumentException("Worker profile not found"));
    }

    private EmployerProfile getAuthenticatedEmployer() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AccessDeniedException("User is not authenticated");
        }

        if (user.role() != Role.EMPLOYER) {
            throw new AccessDeniedException(
                    "Only employers can manage bookings"
            );
        }

        return employerProfileRepository.findByUserAccount_Id(user.id())
                .orElseThrow(() ->
                        new IllegalArgumentException("Employer profile not found"));
    }

    // =====================================================
    // BOOKING VALIDATION
    // =====================================================
    private void validateBookingTime(BookingRequest request) {

        LocalDate workDate = request.getWorkDate();
        LocalTime startTime = request.getStartTime();
        LocalTime endTime = request.getEndTime();

        if (workDate == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Work date, start time and end time are required"
            );
        }

        if (workDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Booking date cannot be in the past"
            );
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "End time must be after start time"
            );
        }
    }

    private void validateWorkerEligibility(WorkerProfile worker) {

        if (worker.getProfileStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Worker profile is not active"
            );
        }

        if (worker.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new IllegalStateException(
                    "Worker profile is not verified"
            );
        }

        if (!worker.isDiscoverable()) {
            throw new IllegalStateException(
                    "Worker is not available for discovery and booking"
            );
        }
    }

    private void validateWorkerAvailability(
            WorkerProfile worker,
            BookingRequest request) {

        Long workerProfileId = worker.getId();

        LocalDate workDate = request.getWorkDate();
        LocalTime requestedStart = request.getStartTime();
        LocalTime requestedEnd = request.getEndTime();

        // Step 1: Check whether date-specific records exist.
        List<WorkerAvailability> dateAvailability =
                workerAvailabilityRepository
                        .findByWorkerProfile_IdAndAvailabilityTypeAndAvailableDate(
                                workerProfileId,
                                AvailabilityType.DATE_SPECIFIC,
                                workDate
                        );

        // Step 2: Use date-specific availability if configured.
        if (!dateAvailability.isEmpty()) {

            boolean available = dateAvailability.stream()
                    .anyMatch(slot ->
                            slot.isAvailable()
                                    && !slot.getStartTime().isAfter(requestedStart)
                                    && !slot.getEndTime().isBefore(requestedEnd)
                    );

            if (!available) {
                throw new IllegalStateException(
                        "Worker is not available for the requested date and time"
                );
            }

            return;
        }

        // Step 3: Fall back to weekly availability.
        List<WorkerAvailability> weeklyAvailability =
                workerAvailabilityRepository
                        .findByWorkerProfile_IdAndAvailabilityTypeAndDayOfWeek(
                                workerProfileId,
                                AvailabilityType.WEEKLY,
                                workDate.getDayOfWeek()
                        );

        boolean available = weeklyAvailability.stream()
                .anyMatch(slot ->
                        slot.isAvailable()
                                && !slot.getStartTime().isAfter(requestedStart)
                                && !slot.getEndTime().isBefore(requestedEnd)
                );

        if (!available) {
            throw new IllegalStateException(
                    "Worker is not available for the requested date and time"
            );
        }
    }

    private void validateNoOverlappingBooking(
            WorkerProfile worker,
            BookingRequest request,
            Long excludedBookingId) {

        boolean overlappingBooking =
                bookingRepository.existsOverlappingBooking(
                        worker.getId(),
                        request.getWorkDate(),
                        request.getStartTime(),
                        request.getEndTime(),
                        BLOCKING_STATUSES,
                        excludedBookingId
                );

        if (overlappingBooking) {
            throw new IllegalStateException(
                    "Worker already has a booking during the requested time"
            );
        }
    }

    private void validateWorkerForBooking(
            WorkerProfile worker,
            BookingRequest request,
            Long excludedBookingId) {

        validateBookingTime(request);

        validateWorkerEligibility(worker);

        validateWorkerAvailability(worker, request);

        validateNoOverlappingBooking(
                worker,
                request,
                excludedBookingId
        );
    }

    // =====================================================
    // CREATE BOOKING
    // =====================================================

    @Override
    public BookingResponse createBooking(BookingRequest request) {

        EmployerProfile employer = getAuthenticatedEmployer();

        WorkerProfile worker = workerProfileRepository
                .findById(request.getWorkerProfileId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Worker profile not found"));

        validateWorkerForBooking(worker, request, null);

        Booking booking = new Booking();

        booking.setEmployerProfile(employer);
        booking.setWorkerProfile(worker);
        booking.setJobTitle(request.getJobTitle());
        booking.setDescription(request.getDescription());
        booking.setWorkDate(request.getWorkDate());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setLocation(request.getLocation());
        booking.setHourlyRate(request.getHourlyRate());
        booking.setStatus(BookingStatus.PENDING);

        Booking savedBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(savedBooking);
    }

    // =====================================================
    // GET BOOKING BY ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId) {

        EmployerProfile employer = getAuthenticatedEmployer();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "",
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getEmployerProfile().getId().equals(employer.getId())) {
            throw new AccessDeniedException(
                    "You cannot access this booking"
            );
        }

        return bookingMapper.toResponse(booking);
    }

    // =====================================================
    // GET ALL EMPLOYER BOOKINGS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {

        EmployerProfile employer = getAuthenticatedEmployer();

        return bookingRepository
                .findAllByEmployerProfile_Id(employer.getId())
                .stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    // =====================================================
    // UPDATE BOOKING
    // =====================================================

    @Override
    public BookingResponse updateBooking(
            Long bookingId,
            BookingRequest request) {

        EmployerProfile employer = getAuthenticatedEmployer();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getEmployerProfile().getId().equals(employer.getId())) {
            throw new AccessDeniedException(
                    "You cannot update this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending bookings can be updated"
            );
        }

        WorkerProfile worker = workerProfileRepository
                .findById(request.getWorkerProfileId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Worker profile not found"));

        // Exclude the current booking from overlap validation.
        validateWorkerForBooking(worker, request, booking.getId());

        booking.setWorkerProfile(worker);
        booking.setJobTitle(request.getJobTitle());
        booking.setDescription(request.getDescription());
        booking.setWorkDate(request.getWorkDate());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setLocation(request.getLocation());
        booking.setHourlyRate(request.getHourlyRate());

        Booking updatedBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(updatedBooking);
    }

    // =====================================================
    // DELETE BOOKING
    // =====================================================

    @Override
    public void deleteBooking(Long bookingId) {

        EmployerProfile employer = getAuthenticatedEmployer();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getEmployerProfile().getId().equals(employer.getId())) {
            throw new AccessDeniedException(
                    "You cannot delete this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending bookings can be deleted"
            );
        }

        bookingRepository.delete(booking);
    }

    // =====================================================
    // ACCEPT BOOKING
    // =====================================================

    @Override
    public BookingResponse acceptBooking(Long bookingId) {

        WorkerProfile worker = getAuthenticatedWorker();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        // Verify booking ownership.
        if (!booking.getWorkerProfile().getId().equals(worker.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to accept this booking"
            );
        }

        // Only pending bookings can be accepted.
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending bookings can be accepted"
            );
        }

        // Rebuild the request using the existing booking details.
        BookingRequest request = new BookingRequest();

        request.setWorkerProfileId(worker.getId());
        request.setWorkDate(booking.getWorkDate());
        request.setStartTime(booking.getStartTime());
        request.setEndTime(booking.getEndTime());

        // Revalidate eligibility, availability and booking conflicts.
        validateWorkerForBooking(
                worker,
                request,
                booking.getId()
        );

        // Accept booking.
        booking.setStatus(BookingStatus.ACCEPTED);

        Booking updatedBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(updatedBooking);
    }

    // =====================================================
    // REJECT BOOKING
    // =====================================================

    @Override
    public BookingResponse rejectBooking(Long bookingId) {

        WorkerProfile worker = getAuthenticatedWorker();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getWorkerProfile().getId().equals(worker.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to reject this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending bookings can be rejected"
            );
        }

        booking.setStatus(BookingStatus.REJECTED);

        Booking updatedBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(updatedBooking);
    }

    // =====================================================
    // GET MY BOOKINGS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings() {

        WorkerProfile worker = getAuthenticatedWorker();

        List<Booking> bookings =
                bookingRepository.findAllByWorkerProfile_Id(worker.getId());

        return bookings.stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    // =====================================================
    // CANCEL BOOKING
    // =====================================================

    @Override
    public BookingResponse cancelBooking(Long bookingId) {

        EmployerProfile employer = getAuthenticatedEmployer();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));

        if (!booking.getEmployerProfile().getId().equals(employer.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to cancel this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.ACCEPTED) {

            throw new IllegalStateException(
                    "Only pending or accepted bookings can be cancelled"
            );
        }

        booking.setStatus(BookingStatus.CANCELLED);

        Booking cancelledBooking = bookingRepository.save(booking);

        return bookingMapper.toResponse(cancelledBooking);
    }
    @Override
    public BookingResponse startBooking(Long bookingId) {

        WorkerProfile worker = getAuthenticatedWorker();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getWorkerProfile().getId().equals(worker.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to start this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.ACCEPTED) {
            throw new IllegalStateException(
                    "Only accepted bookings can be started"
            );
        }

        booking.setStatus(BookingStatus.IN_PROGRESS);

        return bookingMapper.toResponse(
                bookingRepository.save(booking)
        );
    }

    @Override
    public BookingResponse completeBooking(Long bookingId) {

        WorkerProfile worker = getAuthenticatedWorker();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found: " + bookingId
                        ));

        if (!booking.getWorkerProfile().getId().equals(worker.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to complete this booking"
            );
        }

        if (booking.getStatus() != BookingStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Only in-progress bookings can be completed"
            );
        }

        booking.setStatus(BookingStatus.COMPLETED);

        return bookingMapper.toResponse(
                bookingRepository.save(booking)
        );
    }
}
