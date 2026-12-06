package com.Swapnanil.projects.airBnbApp.service;

import com.Swapnanil.projects.airBnbApp.dto.BookingDto;
import com.Swapnanil.projects.airBnbApp.dto.BookingRequest;
import com.Swapnanil.projects.airBnbApp.dto.HotelReportDto;
import com.Swapnanil.projects.airBnbApp.entity.*;
import com.Swapnanil.projects.airBnbApp.entity.enums.RefundStatus;
import com.Swapnanil.projects.airBnbApp.repository.*;
import com.Swapnanil.projects.airBnbApp.entity.enums.BookingStatus;
import com.Swapnanil.projects.airBnbApp.exception.ResourceNotFoundException;
import com.Swapnanil.projects.airBnbApp.exception.UnAuthorisedException;

import com.Swapnanil.projects.airBnbApp.strategy.PricingService;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.RefundCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;
import com.google.gson.JsonParser;

import static com.Swapnanil.projects.airBnbApp.util.AppUtils.getCurrentUser;

@Service
@Slf4j
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService{
    private final GuestRepository guestRepository;
    private final ModelMapper modelMapper;

    private final BookingRepository bookingRepository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final InventoryRepository inventoryRepository;
    private final CheckoutService checkoutService;
    private final PricingService pricingService;
    private final BookingCancellationService bookingCancellationService;

    @Value("${frontend.url}")
    private String frontendUrl;

    @Override
    @Transactional
    public BookingDto initialiseBooking(BookingRequest bookingRequest) {

        log.info("Initialising booking for hotel : {}, room: {}, date {}-{}", bookingRequest.getHotelId(),
                bookingRequest.getRoomId(), bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());

        Hotel hotel = hotelRepository.findById(bookingRequest.getHotelId()).orElseThrow(() ->
                new ResourceNotFoundException("Hotel not found with id: "+bookingRequest.getHotelId()));

        Room room = roomRepository.findById(bookingRequest.getRoomId()).orElseThrow(() ->
                new ResourceNotFoundException("Room not found with id: "+bookingRequest.getRoomId()));

        List<Inventory> inventoryList = inventoryRepository.findAndLockAvailableInventory(room.getId(),
                bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate(), bookingRequest.getRoomsCount());

        long daysCount = ChronoUnit.DAYS.between(bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate())+1;

        if (inventoryList.size() != daysCount) {
            throw new IllegalStateException("Room is not available anymore");
        }

        // Reserve the room/ update the booked count of inventories
        inventoryRepository.initBooking(room.getId(), bookingRequest.getCheckInDate(),
                bookingRequest.getCheckOutDate(), bookingRequest.getRoomsCount());

        BigDecimal priceForOneRoom = pricingService.calculateTotalPrice(inventoryList);
        BigDecimal totalPrice = priceForOneRoom.multiply(BigDecimal.valueOf(bookingRequest.getRoomsCount()));

        Booking booking = Booking.builder()
                .bookingStatus(BookingStatus.RESERVED)
                .hotel(hotel)
                .room(room)
                .checkInDate(bookingRequest.getCheckInDate())
                .checkOutDate(bookingRequest.getCheckOutDate())
                .user(getCurrentUser())
                .roomsCount(bookingRequest.getRoomsCount())
                .amount(totalPrice)
                .build();

        booking = bookingRepository.save(booking);
        return modelMapper.map(booking, BookingDto.class);
    }

    @Override
    @Transactional
    public BookingDto addGuests(Long bookingId, List<Long> guestIdList) {

        log.info("Adding guests for booking with id: {}", bookingId);

        Booking booking = bookingRepository.findById(bookingId).orElseThrow(() ->
                new ResourceNotFoundException("Booking not found with id: "+bookingId));
        User user = getCurrentUser();

        if (!user.equals(booking.getUser())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }

        if (hasBookingExpired(booking)) {
            throw new IllegalStateException("Booking has already expired");
        }

        if(booking.getBookingStatus() != BookingStatus.RESERVED) {
            throw new IllegalStateException("Booking is not under reserved state, cannot add guests");
        }

        for (Long guestId: guestIdList) {
            Guest guest = guestRepository.findById(guestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Guest not found with id: "+guestId));
            booking.getGuests().add(guest);
        }

        booking.setBookingStatus(BookingStatus.GUESTS_ADDED);
        booking = bookingRepository.save(booking);
        return modelMapper.map(booking, BookingDto.class);
    }

    @Override
    @Transactional
    public String initiatePayments(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResourceNotFoundException("Booking not found with id: "+bookingId)
        );
        User user = getCurrentUser();
        if (!user.equals(booking.getUser())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }
        if (hasBookingExpired(booking)) {
            throw new IllegalStateException("Booking has already expired");
        }

        String sessionUrl = checkoutService.getCheckoutSession(booking,
                frontendUrl+"/payments/" +bookingId +"/status",
                frontendUrl+"/payments/" +bookingId +"/status");

        booking.setBookingStatus(BookingStatus.PAYMENTS_PENDING);
        bookingRepository.save(booking);

        return sessionUrl;
    }




    @Override
    @Transactional
    public void capturePayment(Event event) {

        log.info("Received Stripe event type: {}", event.getType());

        // 1. Existing payment confirmation flow
        if ("checkout.session.completed".equals(event.getType())) {

            String sessionId = JsonParser
                    .parseString(event.getDataObjectDeserializer().getRawJson())
                    .getAsJsonObject()
                    .get("id")
                    .getAsString();

            log.info("Checkout Session ID received: {}", sessionId);

            Booking booking = bookingRepository
                    .findByPaymentSessionId(sessionId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Booking not found for session ID: " + sessionId
                    ));

            // Do not allow a late checkout event to undo cancellation
            if (booking.getBookingStatus() == BookingStatus.CANCELLATION_PENDING
                    || booking.getBookingStatus() == BookingStatus.CANCELLED) {

                log.warn(
                        "Ignoring checkout completion for booking in cancellation state. Booking ID: {}",
                        booking.getId()
                );
                return;
            }

            booking.setBookingStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);

            inventoryRepository.findAndLockReservedInventory(
                    booking.getRoom().getId(),
                    booking.getCheckInDate(),
                    booking.getCheckOutDate(),
                    booking.getRoomsCount()
            );

            inventoryRepository.confirmBooking(
                    booking.getRoom().getId(),
                    booking.getCheckInDate(),
                    booking.getCheckOutDate(),
                    booking.getRoomsCount()
            );

            log.info(
                    "Successfully confirmed the booking for Booking ID: {}",
                    booking.getId()
            );

            // 2. Stripe refund status events
        } else if (
                "refund.updated".equals(event.getType())
                        || "refund.failed".equals(event.getType())
        ) {

            String refundJson = event.getDataObjectDeserializer()
                    .getRawJson();

            var refundObject = JsonParser.parseString(refundJson)
                    .getAsJsonObject();

            String refundId = refundObject.get("id").getAsString();
            String stripeStatus = refundObject.get("status").getAsString();

            log.info(
                    "Stripe refund ID: {}, status: {}",
                    refundId,
                    stripeStatus
            );

            // Read the PaymentIntent ID from the Stripe refund object
            String paymentIntentId = null;

            if (refundObject.has("payment_intent")
                    && !refundObject.get("payment_intent").isJsonNull()) {

                paymentIntentId = refundObject
                        .get("payment_intent")
                        .getAsString();
            }

            // First, try to find the booking using the saved refund ID
            Booking booking = bookingRepository
                    .findByStripeRefundId(refundId)
                    .orElse(null);

            // If the refund ID wasn't saved yet, use the PaymentIntent ID
            if (booking == null && paymentIntentId != null) {

                booking = bookingRepository
                        .findByStripePaymentIntentId(paymentIntentId)
                        .orElse(null);
            }

            if (booking == null) {
                throw new IllegalStateException(
                        "Booking not found for refund ID: " + refundId
                                + " or PaymentIntent ID: " + paymentIntentId
                );
            }

            RefundStatus refundStatus;

            if ("succeeded".equals(stripeStatus)) {
                refundStatus = RefundStatus.SUCCEEDED;

            } else if ("failed".equals(stripeStatus)
                    || "canceled".equals(stripeStatus)) {

                refundStatus = RefundStatus.FAILED;

            } else {
                refundStatus = RefundStatus.PENDING;
            }

            // Ignore duplicate successful events after cancellation
            if (booking.getBookingStatus() == BookingStatus.CANCELLED
                    && refundStatus == RefundStatus.SUCCEEDED) {

                log.info(
                        "Booking already cancelled. Booking ID: {}",
                        booking.getId()
                );
                return;
            }

            // Do not let an outdated event downgrade a successful refund
            if (booking.getRefundStatus() == RefundStatus.SUCCEEDED
                    && refundStatus != RefundStatus.SUCCEEDED) {

                log.info(
                        "Ignoring outdated refund event for Booking ID: {}",
                        booking.getId()
                );
                return;
            }

            // Save Stripe's latest refund status
            bookingCancellationService.recordRefundResult(
                    booking.getId(),
                    refundId,
                    refundStatus
            );

            // Finalize cancellation only after refund succeeds
            if (refundStatus == RefundStatus.SUCCEEDED) {
                bookingCancellationService.finalizeCancellation(
                        booking.getId()
                );
            }

            log.info(
                    "Processed refund event for Booking ID: {}, refund status: {}",
                    booking.getId(),
                    refundStatus
            );

        } else {
            log.warn("Unhandled event type: {}", event.getType());
        }
    }







    @Override
    public void cancelBooking(Long bookingId) {

        User user = getCurrentUser();

        int attempt = bookingCancellationService
                .startCancellation(bookingId, user);

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found with id: " + bookingId
                        )
                );

        // If already cancelled, do nothing.
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            return;
        }

        // If refund already succeeded, finish cancellation.
        // Do not request another refund.
        if (booking.getRefundStatus() == RefundStatus.SUCCEEDED) {
            bookingCancellationService.finalizeCancellation(bookingId);
            return;
        }

        try {

            String paymentIntentId =
                    booking.getStripePaymentIntentId();

            // Retrieve PaymentIntent from Checkout Session
            // only if it has not already been saved.
            if (paymentIntentId == null || paymentIntentId.isBlank()) {

                if (booking.getPaymentSessionId() == null
                        || booking.getPaymentSessionId().isBlank()) {
                    throw new RuntimeException(
                            "Checkout Session ID is missing"
                    );
                }

                Session session = Session.retrieve(
                        booking.getPaymentSessionId()
                );

                paymentIntentId = session.getPaymentIntent();

                if (paymentIntentId == null
                        || paymentIntentId.isBlank()) {
                    throw new RuntimeException(
                            "PaymentIntent is not available"
                    );
                }

                bookingCancellationService.recordPaymentIntent(
                        bookingId,
                        paymentIntentId
                );
            }

            RefundCreateParams refundParams =
                    RefundCreateParams.builder()
                            .setPaymentIntent(paymentIntentId)
                            .putMetadata(
                                    "bookingId",
                                    bookingId.toString()
                            )
                            .putMetadata(
                                    "refundAttempt",
                                    String.valueOf(attempt)
                            )
                            .build();

            RequestOptions requestOptions =
                    RequestOptions.builder()
                            .setIdempotencyKey(
                                    "booking-refund-" + bookingId
                                            + "-attempt-" + attempt
                            )
                            .build();

            Refund refund = Refund.create(
                    refundParams,
                    requestOptions
            );

            RefundStatus refundStatus;

            if ("succeeded".equals(refund.getStatus())) {
                refundStatus = RefundStatus.SUCCEEDED;
            } else if ("failed".equals(refund.getStatus())
                    || "canceled".equals(refund.getStatus())) {
                refundStatus = RefundStatus.FAILED;
            } else {
                refundStatus = RefundStatus.PENDING;
            }

            bookingCancellationService.recordRefundResult(
                    bookingId,
                    refund.getId(),
                    refundStatus,
                    attempt
            );

            if (refundStatus == RefundStatus.SUCCEEDED) {
                bookingCancellationService.finalizeCancellation(
                        bookingId
                );
            }

        } catch (StripeException e) {

            // Keep refund status PENDING.
            // Retrying uses the same idempotency key.
            throw new RuntimeException(
                    "Refund result is uncertain. Please retry cancellation.",
                    e
            );
        }
    }




    @Override
    public BookingStatus getBookingStatus(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResourceNotFoundException("Booking not found with id: "+bookingId)
        );
        User user = getCurrentUser();
        if (!user.equals(booking.getUser())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }

        return booking.getBookingStatus();
    }

    @Override
    public List<BookingDto> getAllBookingsByHotelId(Long hotelId) {
        Hotel hotel = hotelRepository.findById(hotelId).orElseThrow(() -> new ResourceNotFoundException("Hotel not " +
                "found with ID: "+hotelId));
        User user = getCurrentUser();

        log.info("Getting all booking for the hotel with ID: {}", hotelId);

        if(!user.equals(hotel.getOwner())) throw new AccessDeniedException("You are not the owner of hotel with id: "+hotelId);

        List<Booking> bookings = bookingRepository.findByHotel(hotel);

        return bookings.stream()
                .map((element) -> modelMapper.map(element, BookingDto.class))
                .collect(Collectors.toList());
    }

    @Override
    public HotelReportDto getHotelReport(Long hotelId, LocalDate startDate, LocalDate endDate) {

        Hotel hotel = hotelRepository.findById(hotelId).orElseThrow(() -> new ResourceNotFoundException("Hotel not " +
                "found with ID: "+hotelId));
        User user = getCurrentUser();

        log.info("Generating report for hotel with ID: {}", hotelId);

        if(!user.equals(hotel.getOwner())) throw new AccessDeniedException("You are not the owner of hotel with id: "+hotelId);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        List<Booking> bookings = bookingRepository.findByHotelAndCreatedAtBetween(hotel, startDateTime, endDateTime);

        Long totalConfirmedBookings = bookings
                .stream()
                .filter(booking -> booking.getBookingStatus() == BookingStatus.CONFIRMED)
                .count();

        BigDecimal totalRevenueOfConfirmedBookings = bookings.stream()
                .filter(booking -> booking.getBookingStatus() == BookingStatus.CONFIRMED)
                .map(Booking::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgRevenue = totalConfirmedBookings == 0 ? BigDecimal.ZERO :
                totalRevenueOfConfirmedBookings.divide(BigDecimal.valueOf(totalConfirmedBookings), RoundingMode.HALF_UP);

        return new HotelReportDto(totalConfirmedBookings, totalRevenueOfConfirmedBookings, avgRevenue);
    }

    @Override
    public List<BookingDto> getMyBookings() {
        User user = getCurrentUser();

        return bookingRepository.findByUser(user)
                .stream().
                map((element) -> modelMapper.map(element, BookingDto.class))
                .collect(Collectors.toList());
    }

    public boolean hasBookingExpired(Booking booking) {
        return booking.getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now());
    }
}
