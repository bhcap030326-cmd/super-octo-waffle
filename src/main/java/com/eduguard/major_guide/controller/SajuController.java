package com.eduguard.major_guide.controller;

import com.eduguard.major_guide.dto.SajuRequest;
import com.eduguard.major_guide.service.SajuService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.OPTIONS}, allowedHeaders = "*")
public class SajuController {

    private final SajuService sajuService; // 서비스 연결

    public SajuController(SajuService sajuService) {
        this.sajuService = sajuService;
    }

    @PostMapping("/analyze")
    //@CrossOrigin(origins = "http://localhost:5173")
    public ResponseEntity<?> analyze(@RequestBody SajuRequest request) {

        return sajuService.analyzeAll(request);

    }

}