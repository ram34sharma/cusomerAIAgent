package com.acme.supportagent.faq.controller;

import com.acme.supportagent.faq.dto.FaqSearchResultDto;
import com.acme.supportagent.faq.service.FaqService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;

@RestController
@RequestMapping("/api/faqs")
@Validated
public class FaqController {

    private final FaqService faqService;

    public FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    @GetMapping("/search")
    public List<FaqSearchResultDto> search(@RequestParam @NotBlank @Size(min = 2, max = 200) String query,
                                           @RequestParam(defaultValue = "3") @Min(1) @Max(10) int limit) {
        return faqService.search(query, limit);
    }
}
