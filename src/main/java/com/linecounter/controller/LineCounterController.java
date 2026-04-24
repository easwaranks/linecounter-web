package com.linecounter.controller;

import com.linecounter.model.ScanRequest;
import com.linecounter.model.ScanResult;
import com.linecounter.service.LineCounterService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class LineCounterController {

    private final LineCounterService service;

    public LineCounterController(LineCounterService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("scanRequest", new ScanRequest());
        return "index";
    }

    @PostMapping("/scan")
    public String scan(@Valid @ModelAttribute ScanRequest scanRequest,
                       BindingResult bindingResult,
                       Model model) {

        if (bindingResult.hasErrors()) {
            return "index";
        }

        try {
            ScanResult result = service.scan(scanRequest);
            model.addAttribute("result", result);
            model.addAttribute("scanRequest", scanRequest);
            return "result";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "index";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Scan failed: " + e.getMessage());
            return "index";
        }
    }
}
