package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import java.io.InputStream;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

@SpringBootTest
class AiLetterServiceGeminiTest {

    @Autowired
    private AiLetterService aiLetterService;

    @Test
    void pdfAi() throws Exception {
        String text = readPdf("letters/digital-camp.pdf");
        String masked = maskPhoneNumbers(text);

        System.out.println("===== 가린 텍스트 =====\n" + masked);

        LetterAnalysis result = aiLetterService.analyze(masked, LocalDate.of(2026, 9, 28));

        System.out.println("===== 추출 결과 =====\n" + result);
        assertThat(result.category()).isEqualTo(LetterCategory.APPLICATION);
        assertThat(result.dueDate()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(result.tasks()).isNotEmpty();
    }

    private String readPdf(String path) throws Exception {
        try (InputStream in = new ClassPathResource(path).getInputStream();
             PDDocument document = Loader.loadPDF(in.readAllBytes())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String maskPhoneNumbers(String text) {
        return text.replaceAll("\\d{2,3}-\\d{3,4}(-\\d{4})?", "[전화번호]");
    }
}