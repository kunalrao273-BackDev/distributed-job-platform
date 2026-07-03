

            // USE THIS WHEN SHOWCASE
            /*
            String prompt = """
You are an expert document summarizer.

Produce two sections:

Summary:
- Write one paragraph of 3-4 concise sentences.
- State the document's main subject and overall purpose only once.
- Avoid redundancy, filler, or rephrasing the same information.
- Focus only on the most important ideas.

Additional Details:
- List exactly 5 bullet points.
- Each bullet must contain information that does NOT appear in the summary.
- Include concrete facts such as names, numbers, certifications, technologies, dates, achievements, or other notable details.
- Do not repeat or paraphrase information from the summary.

Return plain text only.
Document:

""" + truncatedText;

            */
            package com.Jobplatform.DistributedJobPlatform.executor;

            import com.Jobplatform.DistributedJobPlatform.service.GroqClientService;
            import com.fasterxml.jackson.databind.JsonNode;
            import com.fasterxml.jackson.databind.ObjectMapper;
            import org.apache.pdfbox.Loader;
            import org.apache.pdfbox.pdmodel.PDDocument;
            import org.apache.pdfbox.text.PDFTextStripper;
            import org.springframework.stereotype.Component;

            import java.io.File;

            @Component
            public class PdfInsightExecutor implements JobExecutor {

                private final ObjectMapper objectMapper;
                private final GroqClientService groqClientService;

                private static final int MAX_CHARS_TO_SEND = 6000;

                public PdfInsightExecutor(ObjectMapper objectMapper,
                                          GroqClientService groqClientService) {
                    this.objectMapper = objectMapper;
                    this.groqClientService = groqClientService;
                }

                @Override
                public String getSupportedType() {
                    return "PDF_INSIGHT_EXTRACTION";
                }

                @Override
                public JobExecutionResult execute(String payload) throws JobExecutionException {
                    try {
                        JsonNode node = objectMapper.readTree(payload);
                        String pdfPath = node.get("pdfPath").asText();

                        File pdfFile = new File(pdfPath);
                        if (!pdfFile.exists()) {
                            throw new JobExecutionException("PDF file not found: " + pdfPath);
                        }

                        String extractedText;
                        try (PDDocument document = Loader.loadPDF(pdfFile)) {
                            PDFTextStripper stripper = new PDFTextStripper();
                            extractedText = stripper.getText(document);
                        }

                        if (extractedText == null || extractedText.isBlank()) {
                            throw new JobExecutionException("No extractable text found in PDF: " + pdfPath);
                        }

                        String truncatedText = extractedText.length() > MAX_CHARS_TO_SEND
                                ? extractedText.substring(0, MAX_CHARS_TO_SEND)
                                : extractedText;

                        String prompt = "Summarize the following document in 3-4 sentences covering its overall purpose and main subject. " +
                                "Then list 3-5 additional specific details, facts, or notable points from the document that were NOT " +
                                "already mentioned in your summary - do not repeat information. Respond in plain text only, no markdown formatting." +
                                "\n\nDocument:\n" + truncatedText;

                        String aiResponse = groqClientService.complete(prompt);

                        String resultJson = objectMapper.writeValueAsString(
                                new InsightResult(extractedText.length(), aiResponse));

                        return JobExecutionResult.builder()
                                .success(true)
                                .resultData(resultJson)
                                .message("Extracted insights from PDF: " + pdfFile.getName())
                                .build();

                    } catch (JobExecutionException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new JobExecutionException("Failed to extract PDF insights: " + e.getMessage(), e);
                    }
                }

                private record InsightResult(int originalTextLength, String aiSummary) {}
            }