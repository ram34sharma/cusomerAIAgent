package com.acme.supportagent.faq.service;

import com.acme.supportagent.faq.dto.FaqSearchResultDto;
import com.acme.supportagent.faq.entity.Faq;
import com.acme.supportagent.faq.repository.FaqRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Simple keyword scoring - good enough for a few dozen FAQs and fully predictable in tests.
 * Production upgrade path: database full-text search, or embeddings + a vector store (RAG),
 * hidden behind this same interface so the tool and the controller do not change.
 */
@Service
public class FaqServiceImpl implements FaqService {

    private static final Set<String> STOP_WORDS = new HashSet<String>(Arrays.asList(
            "a", "an", "the", "i", "my", "me", "to", "is", "it", "do", "how", "can", "what",
            "of", "in", "on", "for", "and", "or", "you", "your", "we", "our", "please", "with"));

    private final FaqRepository faqRepository;

    public FaqServiceImpl(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FaqSearchResultDto> search(String query, int maxResults) {
        Set<String> terms = tokenize(query);
        if (terms.isEmpty()) {
            return Collections.emptyList();
        }
        List<FaqSearchResultDto> hits = new ArrayList<FaqSearchResultDto>();
        for (Faq faq : faqRepository.findAll()) {
            int score = score(faq, terms);
            if (score > 0) {
                hits.add(new FaqSearchResultDto(faq.getId(), faq.getQuestion(), faq.getAnswer(),
                        faq.getCategory(), score));
            }
        }
        Collections.sort(hits, new Comparator<FaqSearchResultDto>() {
            @Override
            public int compare(FaqSearchResultDto a, FaqSearchResultDto b) {
                return Integer.compare(b.getScore(), a.getScore());
            }
        });
        return hits.size() > maxResults ? hits.subList(0, maxResults) : hits;
    }

    /** Keyword matches weigh most, then the question, then the answer body. */
    private static int score(Faq faq, Set<String> terms) {
        Set<String> keywords = tokenize(faq.getKeywords());
        Set<String> question = tokenize(faq.getQuestion());
        Set<String> answer = tokenize(faq.getAnswer());
        int score = 0;
        for (String term : terms) {
            if (keywords.contains(term)) {
                score += 3;
            }
            if (question.contains(term)) {
                score += 2;
            }
            if (answer.contains(term)) {
                score += 1;
            }
        }
        return score;
    }

    static Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<String>();
        if (text == null) {
            return tokens;
        }
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() > 1 && !STOP_WORDS.contains(raw)) {
                tokens.add(raw);
            }
        }
        return tokens;
    }
}
