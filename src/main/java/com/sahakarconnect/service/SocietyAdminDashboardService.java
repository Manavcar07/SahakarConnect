
package com.sahakarconnect.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.Society;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.MemberRepository;
import com.sahakarconnect.repository.ServiceRepository;
import com.sahakarconnect.repository.SocietyRepository;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.repository.WorkerRepository;

@Service
public class SocietyAdminDashboardService {

    private final UserRepository userRepository;
    private final SocietyRepository societyRepository;
    private final MemberRepository memberRepository;
    private final WorkerRepository workerRepository;
    private final ServiceRepository serviceRepository;
    private final BookingRepository bookingRepository;

    public SocietyAdminDashboardService(
            UserRepository userRepository,
            SocietyRepository societyRepository,
            MemberRepository memberRepository,
            WorkerRepository workerRepository,
            ServiceRepository serviceRepository,
            BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.societyRepository = societyRepository;
        this.memberRepository = memberRepository;
        this.workerRepository = workerRepository;
        this.serviceRepository = serviceRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOverview(String email) {

        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication is required.");
        }

        User admin = userRepository.findByEmail(email.trim());

        if (admin == null) {
            throw new AccessDeniedException("User account not found.");
        }

        if (admin.getRole() != Role.SOCIETY_ADMIN) {
            throw new AccessDeniedException(
                    "Only Society Admin can access this dashboard."
            );
        }

        // Never accept societyId from the frontend.
        // Resolve society ownership using the authenticated user.
        List<Society> societies =
                societyRepository.findByCreatedBy_Id(admin.getId());

        long totalMembers = 0;
        long totalWorkers = 0;
        long activeServices = 0;
        long totalBookings = 0;
        long activeBookings = 0;

        for (Society society : societies) {

            totalMembers += memberRepository
                    .findBySociety_Id(society.getId()).size();

            List<Worker> workers =
                    workerRepository.findBySociety_Id(society.getId());

            totalWorkers += workers.size();

            for (Worker worker : workers) {

                activeServices += serviceRepository
                        .findByWorker_Id(worker.getId())
                        .stream()
                        .filter(service ->
                                "ACTIVE".equalsIgnoreCase(
                                        service.getStatus()
                                ))
                        .count();

                List<Booking> bookings =
                        bookingRepository.findByWorker_Id(worker.getId());

                totalBookings += bookings.size();

                activeBookings += bookings.stream()
                        .filter(booking ->
                                isActiveBooking(booking.getStatus()))
                        .count();
            }
        }

        Map<String, Object> societyData = null;

        if (!societies.isEmpty()) {
            Society society = societies.get(0);

            societyData = new LinkedHashMap<>();
            societyData.put("id", society.getId());
            societyData.put("name", society.getSocietyName());
            societyData.put("societyName", society.getSocietyName());
            societyData.put("registrationNumber",
                    society.getRegistrationNumber());
            societyData.put("address", society.getAddress());
            societyData.put("city", society.getCity());
            societyData.put("state", society.getState());
            societyData.put("pincode", society.getPincode());
            societyData.put("contactPerson", society.getContactPerson());
            societyData.put("mobileNumber", society.getMobileNumber());
            societyData.put("email", society.getEmail());
            societyData.put("status", society.getStatus());
        }

        Map<String, Object> statistics = new LinkedHashMap<>();
        statistics.put("totalMembers", totalMembers);
        statistics.put("registeredWorkers", totalWorkers);
        statistics.put("activeServices", activeServices);
        statistics.put("totalBookings", totalBookings);
        statistics.put("activeBookings", activeBookings);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("adminName", admin.getFullName());
        response.put("adminEmail", admin.getEmail());
        response.put("society", societyData);
        response.put("societyCount", societies.size());
        response.put("statistics", statistics);

        return response;
    }

    private boolean isActiveBooking(String status) {

        if (status == null) {
            return false;
        }

        String value = status.trim().toUpperCase(Locale.ROOT);

        return value.equals("PENDING")
                || value.equals("ACCEPTED")
                || value.equals("IN_PROGRESS");
    }
}
