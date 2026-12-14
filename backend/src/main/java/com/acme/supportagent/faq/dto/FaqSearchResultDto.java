package com.acme.supportagent.faq.dto;

public class FaqSearchResultDto {

    private final Long faqId;
    private final String question;
    private final String answer;
    private final String category;
    private final int score;

    public FaqSearchResultDto(Long faqId, String question, String answer, String category, int score) {
        this.faqId = faqId;
        this.question = question;
        this.answer = answer;
        this.category = category;
        this.score = score;
    }

    public Long getFaqId() { return faqId; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public String getCategory() { return category; }
    public int getScore() { return score; }
}
