package com.example.spacemission.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    // The React app owns /missions/{id} and /help; a refresh on those URLs must still load the page.
    @GetMapping({"/missions/{id:\\d+}", "/help"})
    public String clientRoute() {
        return "forward:/index.html";
    }
}
