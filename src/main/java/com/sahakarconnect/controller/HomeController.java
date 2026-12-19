
package com.sahakarconnect.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    // Home page
    @GetMapping("/")
    public String home() {
        return "redirect:/index.html";
    }

    // Application health check
    @GetMapping("/hello")
    @ResponseBody
    public String hello() {
        return "Sahakarconnect Application is Running!";
    }

    // API status check
    @GetMapping("/api/status")
    @ResponseBody
    public String status() {
        return "SahakarConnect API is Running Successfully!";
    }
}
