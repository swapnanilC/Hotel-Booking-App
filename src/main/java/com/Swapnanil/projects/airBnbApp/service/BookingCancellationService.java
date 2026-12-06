package com.Swapnanil.projects.airBnbApp.service;


import com.Swapnanil.projects.airBnbApp.entity.Booking;
import com.Swapnanil.projects.airBnbApp.entity.Inventory;
import com.Swapnanil.projects.airBnbApp.entity.User;
import com.Swapnanil.projects.airBnbApp.entity.enums.BookingStatus;
import com.Swapnanil.projects.airBnbApp.entity.enums.RefundStatus;
import com.Swapnanil.projects.airBnbApp.exception.ResourceNotFoundException;
import com.Swapnanil.projects.airBnbApp.exception.UnAuthorisedException;
import com.Swapnanil.projects.airBnbApp.repository.BookingRepository;
import com.Swapnanil.projects.airBnbApp.repository.InventoryRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingCancellationService {

    private final BookingRepository bookingRepository;
    private final InventoryRepository inventoryRepository;

    @Transactional
    public int startCancellation(Long bookingId, User user) {

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        if (!user.equals(booking.getUser())) {
            throw new RuntimeException("You are not allowed to cancel this booking");
        }

        // Already cancelled: do not create another refund attempt.
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            return booking.getRefundAttempt();
        }

        if (booking.getBookingStatus() == BookingStatus.CONFIRMED) {

            booking.setBookingStatus(BookingStatus.CANCELLATION_PENDING);
            booking.setRefundStatus(RefundStatus.PENDING);

            int nextAttempt = booking.getRefundAttempt() == null
                    ? 1
                    : booking.getRefundAttempt() + 1;

            booking.setRefundAttempt(nextAttempt);
            booking.setStripeRefundId(null);

        } else if (
                booking.getBookingStatus() == BookingStatus.CANCELLATION_PENDING
        ) {

            if (booking.getRefundStatus() == RefundStatus.FAILED) {

                // A definitive failure permits a new refund attempt.
                int nextAttempt = booking.getRefundAttempt() + 1;

                booking.setRefundAttempt(nextAttempt);
                booking.setRefundStatus(RefundStatus.PENDING);
                booking.setStripeRefundId(null);

            } else if (
                    booking.getRefundStatus() == RefundStatus.SUCCEEDED
            ) {

                // Keep succeeded. Caller should finalize without calling Stripe.
                return booking.getRefundAttempt();
            }

            // PENDING: reuse the same attempt and idempotency key.

        } else {
            throw new RuntimeException(
                    "Booking cannot be cancelled from status: "
                            + booking.getBookingStatus()
            );
        }

        bookingRepository.save(booking);

        return booking.getRefundAttempt();
    }

    @Transactional
    public void recordPaymentIntent(
            Long bookingId,
            String paymentIntentId
    ) {

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        if (booking.getBookingStatus() != BookingStatus.CANCELLATION_PENDING) {
            return;
        }

        if (booking.getStripePaymentIntentId() == null) {
            booking.setStripePaymentIntentId(paymentIntentId);
        }

        bookingRepository.save(booking);
    }

    @Transactional
    public void recordRefundResult(
            Long bookingId,
            String refundId,
            RefundStatus refundStatus,
            int attempt
    ) {

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        // Ignore events belonging to an older refund attempt.
        if (booking.getRefundAttempt() != attempt) {
            return;
        }

        if (booking.getBookingStatus() != BookingStatus.CANCELLATION_PENDING) {
            return;
        }

        // A successful refund must never be downgraded.
        if (booking.getRefundStatus() == RefundStatus.SUCCEEDED
                && refundStatus != RefundStatus.SUCCEEDED) {
            return;
        }

        // Ignore stale pending events after a definitive failure.
        if (booking.getRefundStatus() == RefundStatus.FAILED
                && refundStatus == RefundStatus.PENDING) {
            return;
        }

        if (refundId != null) {
            booking.setStripeRefundId(refundId);
        }

        booking.setRefundStatus(refundStatus);

        bookingRepository.save(booking);
    }


    @Transactional
    public void recordRefundResult(
            Long bookingId,
            String refundId,
            RefundStatus refundStatus
    ) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        recordRefundResult(
                bookingId,
                refundId,
                refundStatus,
                booking.getRefundAttempt()
        );
    }


    @Transactional
    public void finalizeCancellation(Long bookingId) {

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        // Idempotency: never release inventory twice.
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            return;
        }

        if (booking.getBookingStatus()
                != BookingStatus.CANCELLATION_PENDING) {
            throw new RuntimeException(
                    "Booking is not in cancellation pending state"
            );
        }

        if (booking.getRefundStatus() != RefundStatus.SUCCEEDED) {
            throw new RuntimeException(
                    "Cannot cancel booking before refund succeeds"
            );
        }

        List<Inventory> inventory = inventoryRepository
                .findAndLockInventoryForCancellation(
                        booking.getRoom().getId(),
                        booking.getCheckInDate(),
                        booking.getCheckOutDate()
                );

        long expectedDays = ChronoUnit.DAYS.between(
                booking.getCheckInDate(),
                booking.getCheckOutDate()
        ) + 1;

        if (inventory.size() != expectedDays) {
            throw new RuntimeException(
                    "Inventory records are incomplete for this booking"
            );
        }

        int updatedRows = inventoryRepository.cancelBooking(
                booking.getRoom().getId(),
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getRoomsCount()
        );

        if (updatedRows != expectedDays) {
            throw new RuntimeException(
                    "Inventory release failed. Expected "
                            + expectedDays
                            + " rows but updated "
                            + updatedRows
            );
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }
}
