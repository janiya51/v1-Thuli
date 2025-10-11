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
import com.life_insurance_system.service.ApplicationService;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebController {

    @Autowired
    private UserService userService;

    @Autowired
    private ApplicationService applicationService;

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

    // CSE Functionality
    @GetMapping("/cse/applications")
    public String viewApplications(Model model) {
        model.addAttribute("applications", applicationService.getAllApplications());
        return "cse/view_applications";
    }

    // SIA Functionality
    @GetMapping("/sia/applications")
    public String viewSiaApplications(Model model) {
        model.addAttribute("applications", applicationService.getAllApplications());
        return "sia/view_applications";
    }
}