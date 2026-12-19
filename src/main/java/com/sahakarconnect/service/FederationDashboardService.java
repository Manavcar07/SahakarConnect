
package com.sahakarconnect.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.WorkerStatus;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.MemberRepository;
import com.sahakarconnect.repository.PaymentRepository;
import com.sahakarconnect.repository.SocietyRepository;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.repository.WorkerRepository;

@Service
public class FederationDashboardService {

    private final SocietyRepository societyRepository;
    private final MemberRepository memberRepository;
    private final WorkerRepository workerRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public FederationDashboardService(
            SocietyRepository societyRepository,
            MemberRepository memberRepository,
            WorkerRepository workerRepository,
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository) {

        this.societyRepository = societyRepository;
        this.memberRepository = memberRepository;
        this.workerRepository = workerRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardOverview() {

        Map<String, Object> dashboard = new LinkedHashMap<>();

        // 1. Total societies
        long totalSocieties = societyRepository.count();

        // 2. Active societies
        long activeSocieties =
                societyRepository.countByStatusIgnoreCase("ACTIVE")
                + societyRepository.countByStatusIgnoreCase("APPROVED");

        // 3. Pending society approvals
        long pendingApprovals =
                societyRepository.countByStatusIgnoreCase("PENDING")
                + societyRepository.countByStatusIgnoreCase("UNDER_REVIEW");

        // 4. Cooperative members
        long cooperativeMembers = memberRepository.count();

        // 5. Verified workers
        long verifiedWorkers =
                workerRepository.countByVerificationStatus(
                        WorkerStatus.APPROVED
                );

        // 6. Total bookings
        long totalBookings = bookingRepository.count();

        // 7. Overall successful revenue
        BigDecimal overallRevenue =
                paymentRepository.getTotalPaidRevenue();

        if (overallRevenue == null) {
            overallRevenue = BigDecimal.ZERO;
        }

        // 8. Additional federation user information
        long federationAdmins =
                userRepository.countByRole(Role.FEDERATION_ADMIN);

        // Dashboard response
        dashboard.put("totalSocieties", totalSocieties);
        dashboard.put("activeSocieties", activeSocieties);
        dashboard.put("cooperativeMembers", cooperativeMembers);
        dashboard.put("verifiedWorkers", verifiedWorkers);
        dashboard.put("totalBookings", totalBookings);
        dashboard.put("overallRevenue", overallRevenue);
        dashboard.put("pendingApprovals", pendingApprovals);

        // Welfare module is not implemented yet.
        // Do not display a fabricated fund amount.
        dashboard.put("welfareFund", null);
        dashboard.put("welfareFundAvailable", false);

        dashboard.put("federationAdmins", federationAdmins);

        return dashboard;
    }
}
