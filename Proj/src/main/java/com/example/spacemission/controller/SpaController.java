package com.example.spacemission.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    // The React app owns /missions/{id}; a refresh on that URL must still load the page.
    @GetMapping("/missions/{id:\\d+}")
    public String missionPage() {
        return "forward:/index.html";
    }
}
