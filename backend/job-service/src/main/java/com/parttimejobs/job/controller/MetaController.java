package com.parttimejobs.job.controller;

import com.parttimejobs.job.model.PayType;
import com.parttimejobs.job.model.Shift;
import com.parttimejobs.job.repository.JobRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MetaController {

    private final JobRepository jobRepository;

    public MetaController(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        return Map.of(
                "categories", jobRepository.findDistinctCategories(),
                "cities", jobRepository.findDistinctCities(),
                "payTypes", Arrays.stream(PayType.values()).map(Enum::name).toList(),
                "shifts", Arrays.stream(Shift.values()).map(Enum::name).toList()
        );
    }
}
