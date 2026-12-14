package com.acme.supportagent.faq.service;

import com.acme.supportagent.faq.dto.FaqSearchResultDto;

import java.util.List;

public interface FaqService {

    /** Returns the best-matching FAQs, best first. Empty list when nothing matches. */
    List<FaqSearchResultDto> search(String query, int maxResults);
}
