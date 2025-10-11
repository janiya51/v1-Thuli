package com.life_insurance_system.controller;

import com.life_insurance_system.model.User;
import com.life_insurance_system.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import com.life_insurance_system.model.Application;
import com.life_insurance_system.model.CustomerDetail;
import com.life_insurance_system.model.RiskAssessment;
import com.life_insurance_system.service.ApplicationService;
import com.life_insurance_system.model.Payment;
import com.life_insurance_system.model.Policy;
import com.life_insurance_system.service.PaymentService;
import com.life_insurance_system.service.ClaimService;
import com.life_insurance_system.service.PolicyService;
import com.life_insurance_system.model.SystemAnnouncement;
import com.life_insurance_system.service.PremiumService;
import com.life_insurance_system.service.RiskAssessmentService;
import com.life_insurance_system.model.InternalMessage;
import com.life_insurance_system.service.BeneficiaryService;
import com.life_insurance_system.model.Beneficiary;
import com.life_insurance_system.model.Role;
import com.life_insurance_system.service.InternalMessageService;
import com.life_insurance_system.model.PolicyDispute;
import com.life_insurance_system.service.AuditLogService;
import com.life_insurance_system.service.CustomerDetailService;
import com.life_insurance_system.service.PolicyDisputeService;
import com.life_insurance_system.service.SystemAnnouncementService;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebController {

    @Autowired
    private UserService userService;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private RiskAssessmentService riskAssessmentService;

    @Autowired
    private PremiumService premiumService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PolicyService policyService;

    @Autowired
    private SystemAnnouncementService systemAnnouncementService;

    @Autowired
    private ClaimService claimService;

    @Autowired
    private InternalMessageService internalMessageService;

    @Autowired
    private BeneficiaryService beneficiaryService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private PolicyDisputeService policyDisputeService;

    @Autowired
    private CustomerDetailService customerDetailService;

    @Autowired
    private com.life_insurance_system.repository.RoleRepository roleRepository;

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = userService.loginUser(username, password);
        if (user != null) {
            session.setAttribute("user", user);
            String roleName = user.getRole().getRoleName();
            String path = switch (roleName) {
                case "Customer" -> "/customer/dashboard";
                case "Customer Service Executive" -> "/cse/dashboard";
                case "Senior Insurance Advisor" -> "/sia/dashboard";
                case "Finance Officer" -> "/fo/dashboard";
                case "IT System Analyst" -> "/isa/dashboard";
                case "HR/Admin Manager" -> "/admin/dashboard";
                default -> "/login";
            };
            return "redirect:" + path;
        } else {
            redirectAttributes.addFlashAttribute("error", "Invalid username or password");
            return "redirect:/login";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(com.life_insurance_system.model.User user,
                           @RequestParam("dateOfBirth") String dateOfBirth,
                           @RequestParam("phoneNumber") String phoneNumber,
                           @RequestParam("address") String address,
                           RedirectAttributes redirectAttributes) {

        com.life_insurance_system.model.CustomerDetail customerDetail = new com.life_insurance_system.model.CustomerDetail();
        customerDetail.setDateOfBirth(java.sql.Date.valueOf(dateOfBirth));
        customerDetail.setPhoneNumber(phoneNumber);
        customerDetail.setAddress(address);

        userService.registerUser(user, customerDetail);

        redirectAttributes.addFlashAttribute("success", "Registration successful! Please log in.");
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    // Dashboards for different roles
    @GetMapping("/customer/dashboard")
    public String customerDashboard() { return "customer/dashboard"; }
    @GetMapping("/cse/dashboard")
    public String cseDashboard() { return "cse/dashboard"; }
    @GetMapping("/sia/dashboard")
    public String siaDashboard() { return "sia/dashboard"; }
    @GetMapping("/fo/dashboard")
    public String foDashboard() { return "fo/dashboard"; }
    @GetMapping("/isa/dashboard")
    public String isaDashboard() { return "isa/dashboard"; }
    @GetMapping("/admin/dashboard")
    public String adminDashboard() { return "admin/dashboard"; }

    // Customer Functionality
    @GetMapping("/customer/apply")
    public String applyForPolicy(Model model) {
        model.addAttribute("application", new Application());
        return "customer/apply_policy";
    }

    @PostMapping("/customer/apply")
    public String submitApplication(@ModelAttribute Application application, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        application.setUser(user);
        applicationService.createApplication(application);
        redirectAttributes.addFlashAttribute("success", "Application submitted successfully!");
        return "redirect:/customer/dashboard";
    }

    @GetMapping("/customer/policies")
    public String viewPolicies(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("policies", policyService.getPoliciesByUser(user));
        return "customer/view_policies";
    }

    @GetMapping("/customer/policy/{id}")
    public String viewPolicyDetails(@PathVariable int id, Model model) {
        Policy policy = policyService.getPolicyById(id);
        if (policy != null) {
            model.addAttribute("policy", policy);
            model.addAttribute("payments", paymentService.getPaymentsByPolicy(policy));
            model.addAttribute("beneficiaries", beneficiaryService.getBeneficiariesByPolicy(policy));
        }
        return "customer/view_policy_detail";
    }

    @PostMapping("/customer/policy/add-beneficiary")
    public String addBeneficiary(@ModelAttribute com.life_insurance_system.model.Beneficiary beneficiary, @RequestParam("policyId") int policyId, RedirectAttributes redirectAttributes) {
        Policy policy = policyService.getPolicyById(policyId);
        if (policy != null) {
            beneficiary.setPolicy(policy);
            beneficiaryService.createBeneficiary(beneficiary);
            redirectAttributes.addFlashAttribute("success", "Beneficiary added successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Policy not found!");
        }
        return "redirect:/customer/policy/" + policyId;
    }

    @GetMapping("/customer/policy/delete-beneficiary/{policyId}/{beneficiaryId}")
    public String deleteBeneficiary(@PathVariable int policyId, @PathVariable int beneficiaryId, RedirectAttributes redirectAttributes) {
        beneficiaryService.deleteBeneficiary(beneficiaryId);
        redirectAttributes.addFlashAttribute("success", "Beneficiary removed successfully!");
        return "redirect:/customer/policy/" + policyId;
    }

    @GetMapping("/customer/file-claim")
    public String fileClaimPage(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("claim", new com.life_insurance_system.model.Claim());
        model.addAttribute("policies", policyService.getActivePoliciesByUser(user));
        return "customer/file_claim";
    }

    @PostMapping("/customer/file-claim")
    public String fileClaim(@ModelAttribute com.life_insurance_system.model.Claim claim, @RequestParam("policyId") int policyId, RedirectAttributes redirectAttributes) {
        Policy policy = policyService.getPolicyById(policyId);
        if (policy != null) {
            claim.setPolicy(policy);
            claimService.createClaim(claim);
            redirectAttributes.addFlashAttribute("success", "Claim filed successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Policy not found!");
        }
        return "redirect:/customer/dashboard";
    }

    @GetMapping("/customer/announcements")
    public String viewAnnouncements(Model model) {
        model.addAttribute("announcements", systemAnnouncementService.getAllAnnouncements());
        return "customer/view_announcements";
    }


    // CSE Functionality
    @GetMapping("/cse/applications")
    public String viewApplications(Model model) {
        model.addAttribute("applications", applicationService.getAllApplications());
        return "cse/view_applications";
    }

    @GetMapping("/cse/create-customer")
    public String createCustomerPage(Model model) {
        model.addAttribute("user", new User());
        return "cse/create_customer";
    }

    @PostMapping("/cse/create-customer")
    public String createCustomer(User user,
                                 @RequestParam("dateOfBirth") String dateOfBirth,
                                 @RequestParam("phoneNumber") String phoneNumber,
                                 @RequestParam("address") String address,
                                 RedirectAttributes redirectAttributes) {

        CustomerDetail customerDetail = new CustomerDetail();
        customerDetail.setDateOfBirth(java.sql.Date.valueOf(dateOfBirth));
        customerDetail.setPhoneNumber(phoneNumber);
        customerDetail.setAddress(address);

        userService.registerUser(user, customerDetail);

        redirectAttributes.addFlashAttribute("success", "Customer account created successfully!");
        return "redirect:/cse/dashboard";
    }

    @GetMapping("/cse/application/{id}")
    public String viewApplication(@PathVariable int id, Model model) {
        Application application = applicationService.getApplicationById(id);
        model.addAttribute("application", application);
        return "cse/view_application_detail";
    }

    @PostMapping("/cse/application/updateStatus")
    public String updateApplicationStatus(@RequestParam("applicationId") int applicationId, @RequestParam("status") String status, RedirectAttributes redirectAttributes) {
        Application application = applicationService.getApplicationById(applicationId);
        if (application != null) {
            application.setCurrentStatus(Application.ApplicationStatus.valueOf(status));
            applicationService.updateApplication(application);
            redirectAttributes.addFlashAttribute("success", "Application status updated successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Application not found!");
        }
        return "redirect:/cse/applications";
    }

    @PostMapping("/cse/application/accept")
    public String acceptApplication(@RequestParam("applicationId") int applicationId, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        Application application = applicationService.getApplicationById(applicationId);
        if (application != null && application.getCurrentStatus() == Application.ApplicationStatus.PendingCustomer) {
            application.setCurrentStatus(Application.ApplicationStatus.Accepted);
            applicationService.updateApplication(application);

            Policy policy = new Policy();
            policy.setApplication(application);
            policy.setPolicyNumber("POL-" + java.time.Year.now().getValue() + "-" + application.getApplicationId());
            policy.setStartDate(new java.sql.Date(System.currentTimeMillis()));

            // This is where the premium would be retrieved from the assessment/calculation
            // For now, we'll use the desired coverage as a placeholder
            java.math.BigDecimal premium = premiumService.calculatePremium(application);
            policy.setAnnualPremium(premium);

            policy.setPolicyStatus(Policy.PolicyStatus.Active);
            policyService.createPolicy(policy);

            // Create Payment Schedule
            Payment payment = new Payment();
            payment.setPolicy(policy);
            payment.setFinanceOfficer(user); // This should be the FO who calculated it, but for now we use the CSE
            payment.setAmount(premium);
            payment.setPaymentDate(new java.sql.Date(System.currentTimeMillis()));
            payment.setType(Payment.PaymentType.Schedule);
            payment.setStatus(Payment.PaymentStatus.Due);
            paymentService.createPayment(payment);

            redirectAttributes.addFlashAttribute("success", "Policy created successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Application cannot be accepted at this time.");
        }

        return "redirect:/cse/applications";
    }

    @GetMapping("/cse/review-updates")
    public String reviewCustomerUpdates(Model model) {
        model.addAttribute("customerDetails", customerDetailService.getPendingCustomerDetails());
        return "cse/review_updates";
    }

    @GetMapping("/cse/review-updates/approve/{id}")
    public String approveCustomerUpdate(@PathVariable int id, RedirectAttributes redirectAttributes) {
        customerDetailService.approveCustomerUpdate(id);
        redirectAttributes.addFlashAttribute("success", "Customer update approved successfully!");
        return "redirect:/cse/review-updates";
    }


    // SIA Functionality
    @GetMapping("/sia/applications")
    public String viewSiaApplications(Model model) {
        model.addAttribute("applications", applicationService.getAllApplications());
        return "sia/view_applications";
    }

    @GetMapping("/sia/assess/{id}")
    public String assessApplication(@PathVariable int id, Model model) {
        Application application = applicationService.getApplicationById(id);
        RiskAssessment riskAssessment = new RiskAssessment();
        riskAssessment.setApplication(application);
        model.addAttribute("riskAssessment", riskAssessment);
        return "sia/assess_application";
    }

    @PostMapping("/sia/assess")
    public String submitAssessment(@ModelAttribute RiskAssessment riskAssessment, @RequestParam("applicationId") int applicationId, @RequestParam("status") String status, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        Application application = applicationService.getApplicationById(applicationId);
        riskAssessment.setApplication(application);
        riskAssessment.setAdvisor(user);
        riskAssessmentService.createRiskAssessment(riskAssessment);

        if (application != null) {
            application.setCurrentStatus(Application.ApplicationStatus.valueOf(status));
            applicationService.updateApplication(application);
            redirectAttributes.addFlashAttribute("success", "Assessment submitted and application status updated!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Application not found!");
        }

        return "redirect:/sia/applications";
    }

    @GetMapping("/sia/claims")
    public String viewSiaClaims(Model model) {
        model.addAttribute("claims", claimService.getAllClaims());
        return "sia/view_claims";
    }

    @GetMapping("/sia/reports")
    public String viewSiaReports(Model model) {
        model.addAttribute("assessments", riskAssessmentService.getAllRiskAssessments());
        return "sia/view_reports";
    }

    // FO Functionality
    @GetMapping("/fo/applications")
    public String viewFoApplications(Model model) {
        model.addAttribute("applications", applicationService.getAllApplications());
        return "fo/view_applications";
    }

    @GetMapping("/fo/calculate-premium/{id}")
    public String calculatePremium(@PathVariable int id, Model model) {
        Application application = applicationService.getApplicationById(id);
        java.math.BigDecimal premium = premiumService.calculatePremium(application);
        model.addAttribute("application", application);
        model.addAttribute("premium", premium);
        return "fo/calculate_premium";
    }

    @PostMapping("/fo/finalize-application")
    public String finalizeApplication(@RequestParam("applicationId") int applicationId, @RequestParam("annualPremium") java.math.BigDecimal annualPremium, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }

        Application application = applicationService.getApplicationById(applicationId);
        if (application != null) {
            application.setCurrentStatus(Application.ApplicationStatus.PendingCustomer);
            applicationService.updateApplication(application);

            // The FO's job is to calculate the premium and set the status.
            // The actual policy and payment schedule creation will happen after customer acceptance.

            redirectAttributes.addFlashAttribute("success", "Premium calculated and application finalized!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Application not found!");
        }

        return "redirect:/fo/applications";
    }

    @GetMapping("/fo/payments")
    public String processPayments(Model model) {
        model.addAttribute("policies", policyService.getAllPolicies());
        return "fo/process_payments";
    }

    @GetMapping("/fo/payouts")
    public String processPayouts(Model model) {
        model.addAttribute("claims", claimService.getAllClaims().stream().filter(c -> c.getClaimStatus() == com.life_insurance_system.model.Claim.ClaimStatus.Approved).collect(java.util.stream.Collectors.toList()));
        return "fo/process_payouts";
    }

    @GetMapping("/fo/payment-history")
    public String viewPaymentHistory(Model model) {
        model.addAttribute("payments", paymentService.getAllPayments());
        return "fo/view_payment_history";
    }

    // ISA Functionality
    @GetMapping("/isa/announcements")
    public String manageAnnouncements(Model model) {
        model.addAttribute("announcements", systemAnnouncementService.getAllAnnouncements());
        model.addAttribute("announcement", new SystemAnnouncement());
        return "isa/manage_announcements";
    }

    @PostMapping("/isa/announcements/create")
    public String createAnnouncement(@ModelAttribute SystemAnnouncement announcement, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        announcement.setIsa(user);
        systemAnnouncementService.createAnnouncement(announcement);
        redirectAttributes.addFlashAttribute("success", "Announcement created successfully!");
        return "redirect:/isa/announcements";
    }

    @GetMapping("/isa/announcements/edit/{id}")
    public String editAnnouncementPage(@PathVariable int id, Model model) {
        model.addAttribute("announcement", systemAnnouncementService.getAnnouncementById(id));
        return "isa/edit_announcement";
    }

    @PostMapping("/isa/announcements/edit")
    public String editAnnouncement(@ModelAttribute SystemAnnouncement announcement, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        announcement.setIsa(user);
        systemAnnouncementService.updateAnnouncement(announcement);
        redirectAttributes.addFlashAttribute("success", "Announcement updated successfully!");
        return "redirect:/isa/announcements";
    }

    @GetMapping("/isa/announcements/delete/{id}")
    public String deleteAnnouncement(@PathVariable int id, RedirectAttributes redirectAttributes) {
        systemAnnouncementService.deleteAnnouncement(id);
        redirectAttributes.addFlashAttribute("success", "Announcement deleted successfully!");
        return "redirect:/isa/announcements";
    }

    @GetMapping("/isa/audit-logs")
    public String viewAuditLogs(Model model) {
        model.addAttribute("auditLogs", auditLogService.getAllAuditLogs());
        return "isa/view_audit_logs";
    }

    // Admin Functionality
    @GetMapping("/admin/staff")
    public String manageStaff(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "admin/manage_staff";
    }

    @PostMapping("/admin/staff/create")
    public String createStaff(User user, @RequestParam("roleId") int roleId, RedirectAttributes redirectAttributes) {
        userService.createStaffUser(user, roleId);
        redirectAttributes.addFlashAttribute("success", "Staff account created successfully!");
        return "redirect:/admin/staff";
    }

    @GetMapping("/admin/staff/deactivate/{id}")
    public String deactivateStaff(@PathVariable int id, RedirectAttributes redirectAttributes) {
        userService.deactivateUser(id);
        redirectAttributes.addFlashAttribute("success", "Staff account deactivated successfully!");
        return "redirect:/admin/staff";
    }

    @GetMapping("/admin/staff/edit/{id}")
    public String editStaffPage(@PathVariable int id, Model model) {
        User user = userService.getUserById(id);
        model.addAttribute("user", user);
        model.addAttribute("roles", roleRepository.findAll());
        return "admin/edit_staff";
    }

    @PostMapping("/admin/staff/edit")
    public String editStaff(User user, @RequestParam("roleId") int roleId, @RequestParam(value = "newPassword", required = false) String newPassword, HttpSession session, RedirectAttributes redirectAttributes) {
        User loggedInUser = (User) session.getAttribute("user");
        User existingUser = userService.getUserById(user.getUserId());

        if (existingUser != null && existingUser.getRole().getRoleName().equals("HR/Admin Manager") && loggedInUser.getUserId() != existingUser.getUserId()) {
            redirectAttributes.addFlashAttribute("error", "Cannot edit another admin's account.");
            return "redirect:/admin/staff";
        }

        if (loggedInUser.getUserId() == user.getUserId() && loggedInUser.getRole().getRoleId() != roleId) {
            redirectAttributes.addFlashAttribute("error", "Admin cannot change their own role.");
            return "redirect:/admin/staff";
        }

        if (existingUser != null) {
            existingUser.setFirstName(user.getFirstName());
            existingUser.setLastName(user.getLastName());
            existingUser.setEmail(user.getEmail());
            Role role = roleRepository.findById(roleId).orElse(null);
            if (role != null) {
                existingUser.setRole(role);
            }
            userService.updateUser(existingUser, newPassword);
            redirectAttributes.addFlashAttribute("success", "Staff account updated successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "User not found!");
        }

        return "redirect:/admin/staff";
    }

    @GetMapping("/admin/disputes")
    public String manageDisputes(Model model) {
        model.addAttribute("disputes", policyDisputeService.getAllPolicyDisputes());
        model.addAttribute("newDispute", new PolicyDispute());
        model.addAttribute("policies", policyService.getAllPolicies());
        return "admin/manage_disputes";
    }

    @PostMapping("/admin/disputes/create")
    public String createDispute(@ModelAttribute PolicyDispute newDispute, @RequestParam("policyId") int policyId, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        Policy policy = policyService.getPolicyById(policyId);
        if (policy != null) {
            newDispute.setPolicy(policy);
            newDispute.setAdmin(user);
            newDispute.setResolutionStatus(PolicyDispute.ResolutionStatus.Open);
            policyDisputeService.createPolicyDispute(newDispute);
            redirectAttributes.addFlashAttribute("success", "Dispute created successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Policy not found!");
        }
        return "redirect:/admin/disputes";
    }

    // Messaging Functionality
    @GetMapping("/messages/inbox")
    public String viewInbox(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("messages", internalMessageService.getInbox(user));
        return "messaging/inbox";
    }

    @GetMapping("/messages/compose")
    public String composeMessage(Model model) {
        model.addAttribute("message", new InternalMessage());
        model.addAttribute("staff", userService.getAllUsers().stream().filter(u -> u.getRole().getRoleId() != 1).collect(java.util.stream.Collectors.toList()));
        return "messaging/compose_message";
    }

    @PostMapping("/messages/send")
    public String sendMessage(@ModelAttribute InternalMessage message, @RequestParam("receiverId") int receiverId, HttpSession session, RedirectAttributes redirectAttributes) {
        User sender = (User) session.getAttribute("user");
        if (sender == null) {
            return "redirect:/login";
        }
        User receiver = userService.getAllUsers().stream().filter(u -> u.getUserId() == receiverId).findFirst().orElse(null);
        if (receiver != null) {
            message.setSender(sender);
            message.setReceiver(receiver);
            internalMessageService.sendMessage(message);
            redirectAttributes.addFlashAttribute("success", "Message sent successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Receiver not found!");
        }
        return "redirect:/messages/inbox";
    }

    // Search Functionality
    @GetMapping("/search")
    public String search(@RequestParam("keyword") String keyword, Model model) {
        model.addAttribute("users", userService.searchUsers(keyword));
        return "search_results";
    }

    // Profile Management
    @GetMapping("/profile")
    public String profilePage(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        String dashboardUrl = "/" + user.getRole().getRoleName().toLowerCase().replace(" ", "").replace("/", "and") + "/dashboard";
        model.addAttribute("dashboardUrl", dashboardUrl);
        if (user.getRole().getRoleName().equals("Customer")) {
            model.addAttribute("customerDetail", customerDetailService.getCustomerDetailByUser(user));
        }
        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@ModelAttribute User user, @RequestParam(value = "newPassword", required = false) String newPassword,
                                @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
                                @RequestParam(value = "address", required = false) String address,
                                HttpSession session, RedirectAttributes redirectAttributes) {
        User sessionUser = (User) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/login";
        }

        // Update user details
        sessionUser.setFirstName(user.getFirstName());
        sessionUser.setLastName(user.getLastName());
        sessionUser.setEmail(user.getEmail());

        userService.updateUser(sessionUser, newPassword);

        // Update customer details if applicable
        if (sessionUser.getRole().getRoleName().equals("Customer")) {
            CustomerDetail customerDetail = customerDetailService.getCustomerDetailByUser(sessionUser);
            if(customerDetail != null) {
                customerDetail.setPhoneNumber(phoneNumber);
                customerDetail.setAddress(address);
                customerDetail.setPendingReview(true);
                customerDetailService.updateCustomerDetail(customerDetail);
            }
        }

        redirectAttributes.addFlashAttribute("success", "Profile updated successfully!");

        return "redirect:/profile";
    }
}